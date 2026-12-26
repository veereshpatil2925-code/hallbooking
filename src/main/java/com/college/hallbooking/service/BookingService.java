package com.college.hallbooking.service;

import com.college.hallbooking.model.Booking;
import com.college.hallbooking.model.Coupon;
import com.college.hallbooking.model.SpecialDate;
import com.college.hallbooking.model.Hall;
import com.college.hallbooking.model.User;
import com.college.hallbooking.model.Waitlist;
import com.college.hallbooking.repository.BookingRepository;
import com.college.hallbooking.repository.CouponRepository;
import com.college.hallbooking.repository.SpecialDateRepository;
import com.college.hallbooking.repository.UserRepository;
import com.college.hallbooking.repository.WaitlistRepository;
import com.college.hallbooking.repository.HallRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;

    // One extra service: its name, price, and whether the price is per guest
    public record AddOn(String name, int price, boolean perGuest) {}

    // The extras customers can choose (change prices here)
    public static final List<AddOn> ADD_ONS = List.of(
            new AddOn("Decoration", 15000, false),
            new AddOn("Catering", 350, true),
            new AddOn("DJ & sound", 8000, false),
            new AddOn("Photography", 12000, false)
    );

    // The event types a customer can choose. Anything else is refused, because the price depends on it.
    public static final List<String> EVENT_TYPES = List.of(
            "Wedding", "Reception", "Engagement", "Birthday", "Naming ceremony", "Corporate", "Other");

    // Booking limits: at most 2 years ahead, and at most 5 requests waiting for the admin per customer.
    // Without them one person could block every hall on every day.
    public static final int MAX_DAYS_AHEAD = 730;
    public static final int MAX_WAITING_REQUESTS = 5;

    // The typed coupon code does not exist (the controllers count these, to stop people guessing codes)
    public static class UnknownCouponException extends IllegalArgumentException {
        public UnknownCouponException() {
            super("This coupon code does not exist");
        }
    }

    private final NotificationService notificationService;
    private final WaitlistRepository waitlistRepository;
    private final UserRepository userRepository;
    private final SpecialDateRepository specialDateRepository;
    private final CouponRepository couponRepository;
    private final HallRepository hallRepository;

    // Saturdays and Sundays cost this much extra
    public static final int WEEKEND_EXTRA_PERCENT = 10;

    private static final DateTimeFormatter NICE_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    public BookingService(BookingRepository bookingRepository, NotificationService notificationService,
                          WaitlistRepository waitlistRepository, UserRepository userRepository,
                          SpecialDateRepository specialDateRepository, CouponRepository couponRepository,
                          HallRepository hallRepository) {
        this.hallRepository = hallRepository;
        this.specialDateRepository = specialDateRepository;
        this.couponRepository = couponRepository;
        this.bookingRepository = bookingRepository;
        this.notificationService = notificationService;
        this.waitlistRepository = waitlistRepository;
        this.userRepository = userRepository;
    }

    private String describe(Booking b) {
        return b.getHall().getName() + " on " + b.getEventDate().format(NICE_DATE);
    }

    // A date became free again: tell everyone on its waitlist
    private void notifyWaitlist(Booking b) {
        if (b.getEventDate().isBefore(LocalDate.now()) || !isHallAvailable(b.getHall().getId(), b.getEventDate())) {
            return;
        }
        List<Waitlist> waiting = waitlistRepository
                .findByHallIdAndEventDateOrderByCreatedAtAsc(b.getHall().getId(), b.getEventDate());
        for (Waitlist w : waiting) {
            notificationService.send(w.getUserId(),
                    "Good news! " + describe(b) + " is free again. Book it before someone else does.",
                    "/halls/" + b.getHall().getId() + "?date=" + b.getEventDate());
        }
        waitlistRepository.deleteAll(waiting);
    }

    // Is the hall free on this date? PENDING and APPROVED bookings, and closed days, block it.
    public boolean isHallAvailable(Long hallId, LocalDate date) {
        return closedNote(hallId, date) == null
                && !bookingRepository.existsByHallIdAndEventDateAndStatusIn(
                        hallId, date, List.of("PENDING", "APPROVED"));
    }

    // Admin rules (closed / festival) that apply to this hall on this date
    private List<SpecialDate> rulesFor(Long hallId, LocalDate date) {
        return specialDateRepository.findBySpecialDate(date).stream()
                .filter(s -> s.getHallId() == null || s.getHallId().equals(hallId))
                .toList();
    }

    // Reason the hall is closed on this date, or null if it is open
    public String closedNote(Long hallId, LocalDate date) {
        return rulesFor(hallId, date).stream()
                .filter(s -> "CLOSED".equals(s.getType()))
                .map(s -> s.getNote() == null ? "Closed" : s.getNote())
                .findFirst().orElse(null);
    }

    // Extra % for this date: festival price or weekend, whichever is higher
    public int extraPercent(Long hallId, LocalDate date) {
        int festival = rulesFor(hallId, date).stream()
                .filter(s -> "PEAK".equals(s.getType()))
                .mapToInt(SpecialDate::getExtraPercent).max().orElse(0);
        DayOfWeek day = date.getDayOfWeek();
        int weekend = (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) ? WEEKEND_EXTRA_PERCENT : 0;
        return Math.max(festival, weekend);
    }

    // Calendar: closed days from today onwards (yyyy-MM-dd)
    public List<String> getClosedDates(Long hallId) {
        return specialDateRepository.findBySpecialDateGreaterThanEqualOrderBySpecialDateAsc(LocalDate.now()).stream()
                .filter(s -> "CLOSED".equals(s.getType()))
                .filter(s -> s.getHallId() == null || s.getHallId().equals(hallId))
                .map(s -> s.getSpecialDate().toString())
                .distinct().toList();
    }

    // Booking page: festival days from today onwards, date -> extra %
    public Map<String, Integer> getFestivalDates(Long hallId) {
        Map<String, Integer> result = new LinkedHashMap<>();
        specialDateRepository.findBySpecialDateGreaterThanEqualOrderBySpecialDateAsc(LocalDate.now()).stream()
                .filter(s -> "PEAK".equals(s.getType()))
                .filter(s -> s.getHallId() == null || s.getHallId().equals(hallId))
                .forEach(s -> result.merge(s.getSpecialDate().toString(), s.getExtraPercent(), Integer::max));
        return result;
    }

    // Is this coupon code usable right now? Throws with the reason if not.
    public Coupon checkCoupon(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Enter a coupon code");
        }
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(UnknownCouponException::new);
        validateCoupon(coupon);
        return coupon;
    }

    // Rules a coupon must pass to be used
    private void validateCoupon(Coupon coupon) {
        if (!coupon.isActive()) {
            throw new IllegalArgumentException("This coupon is turned off");
        }
        if (coupon.getValidUntil() != null && coupon.getValidUntil().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("This coupon has expired");
        }
        if (coupon.getMaxUses() != null && coupon.getUsedCount() >= coupon.getMaxUses()) {
            throw new IllegalArgumentException("This coupon has been fully used");
        }
    }

    // Calendar: dates from today onwards that are already taken (yyyy-MM-dd)
    public List<String> getBookedDates(Long hallId) {
        return bookingRepository
                .findByHallIdAndStatusInAndEventDateGreaterThanEqual(
                        hallId, List.of("PENDING", "APPROVED"), LocalDate.now())
                .stream()
                .map(b -> b.getEventDate().toString())
                .distinct()
                .toList();
    }

    // Base price per day, plus a surcharge for bigger event types
    public BigDecimal calculateTotal(Hall hall, String eventType) {
        BigDecimal multiplier = switch (eventType) {
            case "Wedding", "Reception" -> new BigDecimal("1.20");
            case "Corporate" -> new BigDecimal("1.10");
            default -> BigDecimal.ONE;
        };
        return hall.getPricePerDay().multiply(multiplier);
    }

    // Keep only real add-on names, in the standard order
    public List<String> cleanAddOns(List<String> chosen) {
        List<String> result = new ArrayList<>();
        if (chosen == null) {
            return result;
        }
        for (AddOn addOn : ADD_ONS) {
            if (chosen.contains(addOn.name())) {
                result.add(addOn.name());
            }
        }
        return result;
    }

    // Price of the chosen extras for this number of guests
    public BigDecimal calculateAddOns(List<String> chosen, int guests) {
        BigDecimal sum = BigDecimal.ZERO;
        for (AddOn addOn : ADD_ONS) {
            if (chosen.contains(addOn.name())) {
                BigDecimal price = BigDecimal.valueOf(addOn.price());
                sum = sum.add(addOn.perGuest() ? price.multiply(BigDecimal.valueOf(guests)) : price);
            }
        }
        return sum;
    }

    // The event type must be one from the list, written exactly like that
    public void checkEventType(String eventType) {
        if (eventType == null || !EVENT_TYPES.contains(eventType)) {
            throw new IllegalArgumentException("Choose an event type from the list");
        }
    }

    private void checkNotTooFar(LocalDate date) {
        if (date.isAfter(LocalDate.now().plusDays(MAX_DAYS_AHEAD))) {
            throw new IllegalArgumentException("Bookings are open for the next " + MAX_DAYS_AHEAD / 365 + " years only");
        }
    }

    // All in one transaction. The hall row is locked first, so two people booking the
    // same hall at the same moment are handled one after the other (no double booking).
    // READ_COMMITTED is needed for the online database: TiDB normally shows a transaction the data
    // from the moment it STARTED, so the second person would not see the first person's booking.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Booking createBooking(User user, Hall hall, Booking booking) {
        checkEventType(booking.getEventType());
        checkNotTooFar(booking.getEventDate());
        userRepository.lockById(user.getId());
        if (bookingRepository.countByUserIdAndStatus(user.getId(), "PENDING") >= MAX_WAITING_REQUESTS) {
            throw new IllegalStateException("You already have " + MAX_WAITING_REQUESTS
                    + " requests waiting for approval. Please wait until one is approved, or cancel one.");
        }
        hall = hallRepository.lockById(hall.getId())
                .orElseThrow(() -> new IllegalArgumentException("Hall not found"));
        if (booking.getGuests() > hall.getCapacity()) {
            throw new IllegalArgumentException(
                    "Guests exceed the hall capacity of " + hall.getCapacity());
        }
        String closed = closedNote(hall.getId(), booking.getEventDate());
        if (closed != null) {
            throw new IllegalStateException("This hall is closed on " + booking.getEventDate() + " (" + closed + ")");
        }
        if (!isHallAvailable(hall.getId(), booking.getEventDate())) {
            throw new IllegalStateException(
                    "This hall is already booked on " + booking.getEventDate());
        }
        booking.setUser(user);
        booking.setHall(hall);
        List<String> extras = booking.getAddOns() == null || booking.getAddOns().isBlank()
                ? List.of()
                : List.of(booking.getAddOns().split(", "));
        BigDecimal hallPrice = calculateTotal(hall, booking.getEventType())
                .multiply(BigDecimal.valueOf(100 + extraPercent(hall.getId(), booking.getEventDate())))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal subtotal = hallPrice.add(calculateAddOns(extras, booking.getGuests()));

        // Coupon discount (the coupon row is locked so its usage limit cannot be passed)
        Coupon coupon = null;
        BigDecimal discount = BigDecimal.ZERO;
        if (booking.getCouponCode() != null) {
            coupon = couponRepository.lockByCode(booking.getCouponCode().trim())
                    .orElseThrow(UnknownCouponException::new);
            validateCoupon(coupon);
            discount = subtotal.multiply(BigDecimal.valueOf(coupon.getPercentOff()))
                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
            booking.setCouponCode(coupon.getCode());
        }
        booking.setDiscountAmount(discount);
        booking.setTotalAmount(subtotal.subtract(discount));
        booking.setStatus("PENDING");
        booking.setPaymentStatus("UNPAID");
        booking.setTicketCode(newTicketCode());
        Booking saved = bookingRepository.save(booking);
        if (coupon != null) {
            coupon.setUsedCount(coupon.getUsedCount() + 1);
            couponRepository.save(coupon);
        }

        notificationService.send(user.getId(),
                "Booking request sent for " + describe(saved) + ". We'll tell you when it is approved.",
                "/my-bookings");
        for (User admin : userRepository.findByRole("ADMIN")) {
            notificationService.send(admin.getId(),
                    "New booking request from " + user.getName() + ": " + describe(saved),
                    "/admin/bookings?status=PENDING");
        }
        return saved;
    }

    private String newTicketCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

    // Older bookings have no ticket code yet: give them one
    public Booking ensureTicketCode(Booking booking) {
        if (booking.getTicketCode() == null) {
            booking.setTicketCode(newTicketCode());
            return bookingRepository.save(booking);
        }
        return booking;
    }

    public Booking getBooking(Long id) {
        return bookingRepository.findById(id).orElse(null);
    }

    public List<Booking> getBookingsForUser(Long userId) {
        return bookingRepository.findByUserIdOrderByEventDateDesc(userId);
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAllByOrderByEventDateDesc();
    }

    // Simulated payment: no real money moves
    @Transactional
    public void pay(Long bookingId, Long userId, String method) {
        Booking booking = bookingRepository.lockById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
        if (!booking.getUser().getId().equals(userId)) {
            throw new IllegalStateException("You can only pay for your own bookings");
        }
        if (booking.getStatus().equals("CANCELLED") || booking.getStatus().equals("REJECTED")) {
            throw new IllegalStateException("This booking is no longer active");
        }
        if ("PAID".equals(booking.getPaymentStatus())) {
            throw new IllegalStateException("This booking is already paid");
        }
        if (!method.equals("UPI") && !method.equals("CARD") && !method.equals("CASH")) {
            throw new IllegalArgumentException("Invalid payment method");
        }

        booking.setPaymentMethod(method);
        if (method.equals("CASH")) {
            booking.setPaymentStatus("PAY_AT_VENUE");
        } else {
            booking.setPaymentStatus("PAID");
            booking.setTransactionId("TXN" + UUID.randomUUID().toString()
                    .replace("-", "").substring(0, 10).toUpperCase());
            booking.setPaidAt(LocalDateTime.now());
        }
        bookingRepository.save(booking);
    }

    // ---------- Cancellation policy ----------
    // Paid and approved: 30+ days before = 100%, 7-29 days = 50%, less than 7 days = nothing back.
    // Paid but not approved yet: always 100%. Not paid (or pay at venue): nothing to refund.
    public static final int FULL_REFUND_DAYS = 30;
    public static final int HALF_REFUND_DAYS = 7;

    public record RefundInfo(int percent, BigDecimal amount, String reason) {}

    // The policy above for a number of days before the event
    private static int percentForDays(long days) {
        return days >= FULL_REFUND_DAYS ? 100 : (days >= HALF_REFUND_DAYS ? 50 : 0);
    }

    public RefundInfo refundFor(Booking b) {
        if (!"PAID".equals(b.getPaymentStatus())) {
            return new RefundInfo(0, BigDecimal.ZERO, "Nothing was paid online, so there is nothing to refund.");
        }
        // Waiting again because an approved booking was moved? Then the normal policy counts (refundCap is set).
        if ("PENDING".equals(b.getStatus()) && b.getRefundCap() == null) {
            return new RefundInfo(100, b.getTotalAmount(), "Not approved yet, so you get a full refund.");
        }
        long days = ChronoUnit.DAYS.between(LocalDate.now(), b.getEventDate());
        int percent = percentForDays(days);
        String reason = days + " days before the event: " + percent + "% refund.";
        if (b.getRefundCap() != null && b.getRefundCap() < percent) {
            percent = b.getRefundCap();
            reason = "The date was moved when the refund was " + percent + "%, so " + percent + "% comes back.";
        }
        BigDecimal amount = b.getTotalAmount().multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return new RefundInfo(percent, amount, reason);
    }

    // Can this booking still be cancelled? (waiting or approved, the day has not passed, and nobody has arrived yet)
    public boolean canCancel(Booking b) {
        return ("PENDING".equals(b.getStatus()) || "APPROVED".equals(b.getStatus()))
                && b.getCheckedInAt() == null
                && !b.getEventDate().isBefore(LocalDate.now());
    }

    // A user cancels their own booking; the refund follows the policy above
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RefundInfo cancelBooking(Long bookingId, Long userId) {
        Booking booking = bookingRepository.lockById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
        if (!booking.getUser().getId().equals(userId)) {
            throw new IllegalStateException("You can only cancel your own bookings");
        }
        if (!canCancel(booking)) {
            throw new IllegalStateException("This booking can no longer be cancelled");
        }
        RefundInfo refund = refundFor(booking);
        boolean wasApproved = "APPROVED".equals(booking.getStatus());
        booking.setStatus("CANCELLED");
        booking.setCancelledAt(LocalDateTime.now());
        if ("PAID".equals(booking.getPaymentStatus())) {
            booking.setRefundAmount(refund.amount());
            booking.setPaymentStatus(refund.percent() == 100 ? "REFUNDED" : (refund.percent() > 0 ? "PARTLY_REFUNDED" : "NO_REFUND"));
        }
        bookingRepository.save(booking);

        String money = refund.amount().signum() > 0 ? " Refund: Rs " + refund.amount().setScale(0, RoundingMode.HALF_UP) + "." : "";
        notificationService.send(userId, "You cancelled your booking for " + describe(booking) + "." + money, "/my-bookings");
        if (wasApproved) {
            for (User admin : userRepository.findByRole("ADMIN")) {
                notificationService.send(admin.getId(),
                        booking.getUser().getName() + " cancelled an approved booking: " + describe(booking) + "." + money,
                        "/admin/bookings?status=CANCELLED");
            }
        }
        notifyWaitlist(booking);
        return refund;
    }

    // ---------- Reschedule ----------
    // Free once per booking, at least 7 days before the original date. The price stays the same.
    public static final int RESCHEDULE_MIN_DAYS = 7;

    // Why this booking cannot be moved, or null if it can
    public String rescheduleBlock(Booking b) {
        if (!"PENDING".equals(b.getStatus()) && !"APPROVED".equals(b.getStatus())) {
            return "Only waiting or approved bookings can be moved.";
        }
        if (b.getRescheduleCount() >= 1) {
            return "This booking has already been moved once.";
        }
        if (ChronoUnit.DAYS.between(LocalDate.now(), b.getEventDate()) < RESCHEDULE_MIN_DAYS) {
            return "Dates can be changed only " + RESCHEDULE_MIN_DAYS + " or more days before the event.";
        }
        return null;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)     // see createBooking
    public Booking reschedule(Long bookingId, Long userId, LocalDate newDate) {
        Booking booking = bookingRepository.lockById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
        if (!booking.getUser().getId().equals(userId)) {
            throw new IllegalStateException("You can only change your own bookings");
        }
        String block = rescheduleBlock(booking);
        if (block != null) {
            throw new IllegalStateException(block);
        }
        if (newDate == null || newDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Choose a date from today onwards");
        }
        if (newDate.equals(booking.getEventDate())) {
            throw new IllegalArgumentException("Choose a different date");
        }
        checkNotTooFar(newDate);
        // Lock the hall so nobody else can take the new date at the same moment
        Hall hall = hallRepository.lockById(booking.getHall().getId())
                .orElseThrow(() -> new IllegalArgumentException("Hall not found"));
        String closed = closedNote(hall.getId(), newDate);
        if (closed != null) {
            throw new IllegalStateException("The hall is closed on " + newDate.format(NICE_DATE) + " (" + closed + ")");
        }
        if (!isHallAvailable(hall.getId(), newDate)) {
            throw new IllegalStateException("The hall is already booked on " + newDate.format(NICE_DATE));
        }

        Booking oldDay = new Booking();          // used to tell the waitlist that the old date is free
        oldDay.setHall(hall);
        oldDay.setEventDate(booking.getEventDate());

        boolean wasApproved = "APPROVED".equals(booking.getStatus());
        if (wasApproved) {
            // Remember today's refund %, so moving the date and then cancelling cannot give more money back
            booking.setRefundCap(percentForDays(ChronoUnit.DAYS.between(LocalDate.now(), booking.getEventDate())));
        }
        booking.setOriginalDate(booking.getEventDate());
        booking.setEventDate(newDate);
        booking.setRescheduleCount(booking.getRescheduleCount() + 1);
        booking.setStatus("PENDING");            // admin confirms the new date
        Booking saved = bookingRepository.save(booking);

        notificationService.send(userId,
                "Your booking was moved to " + describe(saved) + ". We'll tell you when the new date is approved.",
                "/my-bookings");
        for (User admin : userRepository.findByRole("ADMIN")) {
            notificationService.send(admin.getId(),
                    saved.getUser().getName() + " moved a booking from " + oldDay.getEventDate().format(NICE_DATE)
                            + " to " + describe(saved) + (wasApproved ? ". It needs your approval again." : "."),
                    "/admin/bookings?status=PENDING");
        }
        notifyWaitlist(oldDay);
        return saved;
    }

    // ---------- Other halls free on a date (shown when the chosen hall is taken) ----------
    public List<Hall> freeHallsOn(LocalDate date, Long exceptHallId, int minGuests) {
        if (date == null || date.isBefore(LocalDate.now())) {
            return List.of();
        }
        return hallRepository.findAll().stream()
                .filter(h -> !h.getId().equals(exceptHallId))
                .filter(h -> h.getCapacity() >= minGuests)
                .filter(h -> isHallAvailable(h.getId(), date))
                .sorted((a, b) -> a.getPricePerDay().compareTo(b.getPricePerDay()))
                .limit(3)
                .toList();
    }

    // ---------- Jobs the server runs on its own (see BookingJobs) ----------
    public static final int AUTO_CANCEL_DAYS = 3;

    private boolean isUnpaid(Booking b) {
        return b.getPaymentStatus() == null || "UNPAID".equals(b.getPaymentStatus());
    }

    // Remind customers 7 days and 1 day before their event. Returns how many were sent.
    @Transactional
    public int sendReminders() {
        LocalDate today = LocalDate.now();
        int sent = 0;
        for (Booking b : bookingRepository.findByStatusAndEventDateBetween("APPROVED", today, today.plusDays(7))) {
            long days = ChronoUnit.DAYS.between(today, b.getEventDate());
            if (days <= 1 && !b.isReminder1Sent()) {
                notificationService.send(b.getUser().getId(),
                        (days == 0 ? "Today is the day! " : "Tomorrow is the day! ") + describe(b)
                                + ". Show the QR code on your receipt at the venue.",
                        "/bookings/" + b.getId() + "/receipt");
                b.setReminder1Sent(true);
                b.setReminder7Sent(true);
                bookingRepository.save(b);
                sent++;
            } else if (days > 1 && !b.isReminder7Sent()) {
                notificationService.send(b.getUser().getId(),
                        "Your event is coming up in " + days + " days: " + describe(b)
                                + (isUnpaid(b) ? ". Payment is still pending." : "."),
                        "/my-bookings");
                b.setReminder7Sent(true);
                bookingRepository.save(b);
                sent++;
            }
        }
        return sent;
    }

    // Approved bookings left unpaid for AUTO_CANCEL_DAYS are cancelled. Returns how many.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public int cancelUnpaidBookings() {
        LocalDateTime limit = LocalDateTime.now().minusDays(AUTO_CANCEL_DAYS);
        int count = 0;
        for (Booking b : bookingRepository.findByStatusAndPaymentStatusAndApprovedAtBefore("APPROVED", "UNPAID", limit)) {
            b.setStatus("CANCELLED");
            b.setCancelledAt(LocalDateTime.now());
            bookingRepository.save(b);
            notificationService.send(b.getUser().getId(),
                    "Your booking for " + describe(b) + " was cancelled because it was not paid within "
                            + AUTO_CANCEL_DAYS + " days of approval.",
                    "/my-bookings");
            for (User admin : userRepository.findByRole("ADMIN")) {
                notificationService.send(admin.getId(),
                        "Auto-cancelled (not paid): " + describe(b) + " by " + b.getUser().getName(),
                        "/admin/bookings?status=CANCELLED");
            }
            notifyWaitlist(b);
            count++;
        }
        return count;
    }

    // Admin: approve or reject a booking that is waiting. A cancelled or rejected booking stays that way,
    // because its date may already belong to somebody else.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void updateStatus(Long bookingId, String status) {
        if (!status.equals("APPROVED") && !status.equals("REJECTED")) {
            throw new IllegalArgumentException("Invalid status");
        }
        Booking booking = bookingRepository.lockById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
        if (!"PENDING".equals(booking.getStatus())) {
            throw new IllegalStateException("This booking is already " + booking.getStatus().toLowerCase()
                    + ". Only waiting bookings can be approved or rejected.");
        }
        if (status.equals("APPROVED") && booking.getEventDate().isBefore(LocalDate.now())) {
            throw new IllegalStateException("This event date has already passed, so it cannot be approved. Please reject it.");
        }
        booking.setStatus(status);
        if (status.equals("APPROVED")) {
            booking.setApprovedAt(LocalDateTime.now());
        }
        if (status.equals("REJECTED") && "PAID".equals(booking.getPaymentStatus())) {
            booking.setPaymentStatus("REFUNDED");
            booking.setRefundAmount(booking.getTotalAmount());
        }
        bookingRepository.save(booking);

        if (status.equals("APPROVED")) {
            notificationService.send(booking.getUser().getId(),
                    "Your booking for " + describe(booking) + " is approved! You can open your receipt now."
                            + (isUnpaid(booking) ? " Please pay within " + AUTO_CANCEL_DAYS + " days, or it will be cancelled automatically." : ""),
                    "/bookings/" + booking.getId() + "/receipt");
        } else {
            notificationService.send(booking.getUser().getId(),
                    "Sorry, your booking for " + describe(booking) + " was not approved.",
                    "/my-bookings");
            notifyWaitlist(booking);
        }
    }
}