package com.college.hallbooking.api;

import com.college.hallbooking.model.Booking;
import com.college.hallbooking.model.Hall;
import com.college.hallbooking.model.HallPhoto;
import com.college.hallbooking.model.Notification;
import com.college.hallbooking.model.User;
import com.college.hallbooking.model.Waitlist;
import com.college.hallbooking.repository.HallPhotoRepository;
import com.college.hallbooking.repository.HallRepository;
import com.college.hallbooking.repository.NotificationRepository;
import com.college.hallbooking.repository.ReviewRepository;
import com.college.hallbooking.repository.WaitlistRepository;
import com.college.hallbooking.service.BookingService;
import com.college.hallbooking.service.LoginAttemptService;
import com.college.hallbooking.service.PasswordRules;
import com.college.hallbooking.service.ReviewService;
import com.college.hallbooking.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// JSON API used by the React website (login, halls, booking, payment, my bookings, profile...).
// It reuses the same services as the old pages, so all the rules stay the same.
@RestController
@RequestMapping("/api/v1")
@Tag(name = "React app API", description = "Everything the React website needs")
public class AppApiController {

    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    private final UserService userService;
    private final LoginAttemptService attempts;
    private final BookingService bookingService;
    private final ReviewService reviewService;
    private final HallRepository hallRepository;
    private final HallPhotoRepository photoRepository;
    private final ReviewRepository reviewRepository;
    private final WaitlistRepository waitlistRepository;
    private final NotificationRepository notificationRepository;

    public AppApiController(UserService userService, LoginAttemptService attempts, BookingService bookingService,
                            ReviewService reviewService, HallRepository hallRepository, HallPhotoRepository photoRepository,
                            ReviewRepository reviewRepository, WaitlistRepository waitlistRepository,
                            NotificationRepository notificationRepository) {
        this.userService = userService;
        this.attempts = attempts;
        this.bookingService = bookingService;
        this.reviewService = reviewService;
        this.hallRepository = hallRepository;
        this.photoRepository = photoRepository;
        this.reviewRepository = reviewRepository;
        this.waitlistRepository = waitlistRepository;
        this.notificationRepository = notificationRepository;
    }

    // ---------- What the API receives and sends ----------
    public record UserDto(Long id, String name, String email, String phone, String role, long unread) {}
    public record LoginRequest(String email, String password) {}
    public record RegisterRequest(String name, String email, String phone, String password) {}
    public record ProfileRequest(String name, String phone) {}
    public record PasswordRequest(String current, String password, String confirm) {}
    public record BookRequest(Long hallId, LocalDate eventDate, String eventType, int guests,
                              List<String> addOns, String couponCode) {}
    public record PayRequest(String method) {}
    public record RescheduleRequest(LocalDate newDate) {}
    public record ReviewRequest(int rating, String comment) {}
    public record WaitlistRequest(LocalDate date) {}

    public record HallCard(Long id, String name, String location, int capacity, BigDecimal pricePerDay,
                           String description, String imageUrl, double rating, long reviews) {}
    public record ReviewDto(String userName, int rating, String comment, LocalDateTime createdAt) {}
    public record HallDetails(HallCard hall, List<String> photos, List<String> panoramas,
                              List<String> bookedDates, List<String> closedDates, Map<String, Integer> festivalDates,
                              List<ReviewDto> reviews) {}
    public record AddOnDto(String name, int price, boolean perGuest) {}
    public record BookingInfo(Long id, Long hallId, String hall, String location, LocalDate eventDate,
                              LocalDate originalDate, String eventType, int guests, String addOns,
                              String couponCode, BigDecimal discount, BigDecimal total,
                              String status, String paymentStatus, String paymentMethod, String transactionId,
                              LocalDateTime paidAt, String ticketCode, LocalDateTime checkedInAt,
                              BigDecimal refundAmount, String customerName, String customerPhone,
                              boolean canCancel, Integer refundPercent, BigDecimal refundIfCancelled,
                              String refundReason, String moveBlock) {}
    public record NotificationDto(Long id, String message, String link, boolean seen, LocalDateTime createdAt) {}
    public record Message(String message) {}

    private static ResponseEntity<Object> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiController.ApiError(status.value(), message));
    }

    private static ResponseEntity<Object> loginNeeded() {
        return error(HttpStatus.UNAUTHORIZED, "Please log in first");
    }

    private static User currentUser(HttpSession session) {
        return (User) session.getAttribute("user");
    }

    private UserDto userDto(User u) {
        return new UserDto(u.getId(), u.getName(), u.getEmail(), u.getPhone(), u.getRole(),
                notificationRepository.countByUserIdAndSeenFalse(u.getId()));
    }

    private Map<Long, double[]> ratings() {
        Map<Long, double[]> map = new HashMap<>();
        for (Object[] row : reviewRepository.ratingSummary()) {
            map.put((Long) row[0], new double[]{((Number) row[1]).doubleValue(), ((Number) row[2]).doubleValue()});
        }
        return map;
    }

    private static HallCard card(Hall h, Map<Long, double[]> ratings) {
        double[] r = ratings.getOrDefault(h.getId(), new double[]{0, 0});
        return new HallCard(h.getId(), h.getName(), h.getLocation(), h.getCapacity(), h.getPricePerDay(),
                h.getDescription(), h.getImageUrl(), Math.round(r[0] * 10) / 10.0, (long) r[1]);
    }

    private BookingInfo info(Booking b) {
        boolean canCancel = bookingService.canCancel(b);
        BookingService.RefundInfo refund = canCancel ? bookingService.refundFor(b) : null;
        return new BookingInfo(b.getId(), b.getHall().getId(), b.getHall().getName(), b.getHall().getLocation(),
                b.getEventDate(), b.getOriginalDate(), b.getEventType(), b.getGuests(), b.getAddOns(),
                b.getCouponCode(), b.getDiscountAmount(), b.getTotalAmount(),
                b.getStatus(), b.getPaymentStatus(), b.getPaymentMethod(), b.getTransactionId(),
                b.getPaidAt(), b.getTicketCode(), b.getCheckedInAt(), b.getRefundAmount(),
                b.getUser().getName(), b.getUser().getPhone(),
                canCancel, refund == null ? null : refund.percent(), refund == null ? null : refund.amount(),
                refund == null ? null : refund.reason(), bookingService.rescheduleBlock(b));
    }

    private void signIn(User user, HttpServletRequest request, HttpServletResponse response, HttpSession session) {
        request.changeSessionId();
        session.setAttribute("user", user);
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                user.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }

    // ================= Login =================
    @Operation(summary = "Who is logged in (null if nobody). Also gives the browser its CSRF cookie.")
    @GetMapping("/auth/me")
    public Map<String, Object> me(HttpServletRequest request, CsrfToken csrf) {
        csrf.getToken(); // makes sure the XSRF-TOKEN cookie is sent
        HttpSession session = request.getSession(false);     // false = do not make a session for every visitor
        User user = session == null ? null : currentUser(session);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("user", user == null ? null : userDto(user));
        return body;
    }

    @Operation(summary = "Log in")
    @PostMapping("/auth/login")
    public ResponseEntity<Object> login(@RequestBody LoginRequest body, HttpServletRequest request,
                                        HttpServletResponse response) {
        if (body == null || body.email() == null || body.password() == null) {
            return error(HttpStatus.BAD_REQUEST, "Enter your email and password");
        }
        String account = body.email().trim().toLowerCase();
        String device = request.getRemoteAddr();
        long wait = attempts.minutesBlocked("login", account, device);
        if (wait > 0) {
            return error(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many wrong attempts. Please try again in " + wait + (wait == 1 ? " minute." : " minutes."));
        }
        attempts.failed("login", account, device);      // counted first, taken back if the password is right
        Optional<User> user = userService.login(body.email(), body.password());
        if (user.isEmpty()) {
            return error(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        attempts.succeeded("login", account, device);
        signIn(user.get(), request, response, request.getSession());
        return ResponseEntity.ok(userDto(user.get()));
    }

    @Operation(summary = "Create an account")
    @PostMapping("/auth/register")
    public ResponseEntity<Object> register(@RequestBody RegisterRequest body, HttpServletRequest request) {
        if (body == null) {
            return error(HttpStatus.BAD_REQUEST, "Fill in all the fields");
        }
        String name = body.name() == null ? "" : body.name().trim();
        String email = body.email() == null ? "" : body.email().trim();
        String phone = body.phone() == null ? "" : body.phone().replaceAll("\\D", "");
        String password = body.password() == null ? "" : body.password();
        if (name.isEmpty() || name.length() > 80) return error(HttpStatus.BAD_REQUEST, "Name is required");
        if (email.length() > 120 || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) return error(HttpStatus.BAD_REQUEST, "Enter a valid email");
        if (!phone.matches("\\d{10}")) return error(HttpStatus.BAD_REQUEST, "Phone must be 10 digits");
        String problem = PasswordRules.problem(password, email);
        if (problem != null) return error(HttpStatus.BAD_REQUEST, problem);
        // One device cannot make hundreds of accounts
        String device = request.getRemoteAddr();
        if (attempts.minutesBlocked("register", device, LoginAttemptService.MAX_NEW_ACCOUNTS) > 0) {
            return error(HttpStatus.TOO_MANY_REQUESTS, "Too many new accounts from this device. Please try again later.");
        }
        attempts.count("register", device);
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPassword(password);
        try {
            userService.register(user);
        } catch (IllegalStateException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(new Message("Registration successful! Please log in."));
    }

    @Operation(summary = "Log out")
    @PostMapping("/auth/logout")
    public Message logout(HttpSession session) {
        SecurityContextHolder.clearContext();
        session.invalidate();
        return new Message("Logged out");
    }

    // ================= Halls =================
    @Operation(summary = "All halls with their star rating")
    @GetMapping("/halls/cards")
    public List<HallCard> hallCards() {
        Map<Long, double[]> ratings = ratings();
        return hallRepository.findAll().stream().map(h -> card(h, ratings)).toList();
    }

    @Operation(summary = "Everything about one hall: photos, calendar dates and reviews")
    @GetMapping("/halls/{id}/details")
    public ResponseEntity<Object> hallDetails(@PathVariable("id") Long id) {
        Hall hall = hallRepository.findById(id).orElse(null);
        if (hall == null) {
            return error(HttpStatus.NOT_FOUND, "Hall not found");
        }
        List<HallPhoto> photos = new ArrayList<>(photoRepository.findByHallIdAndPanoramaOrderByIdAsc(id, false));
        photos.sort((a, b) -> Boolean.compare(!a.getUrl().equals(hall.getImageUrl()), !b.getUrl().equals(hall.getImageUrl())));
        List<ReviewDto> reviews = reviewRepository.findByHallIdOrderByCreatedAtDesc(id).stream()
                .map(r -> new ReviewDto(r.getUserName(), r.getRating(), r.getComment(), r.getCreatedAt())).toList();
        return ResponseEntity.ok(new HallDetails(card(hall, ratings()),
                photos.stream().map(HallPhoto::getUrl).toList(),
                photoRepository.findByHallIdAndPanoramaOrderByIdAsc(id, true).stream().map(HallPhoto::getUrl).toList(),
                bookingService.getBookedDates(id), bookingService.getClosedDates(id),
                bookingService.getFestivalDates(id), reviews));
    }

    @Operation(summary = "Extras that can be added to a booking, and the weekend extra %")
    @GetMapping("/add-ons")
    public Map<String, Object> addOns() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("addOns", BookingService.ADD_ONS.stream().map(a -> new AddOnDto(a.name(), a.price(), a.perGuest())).toList());
        body.put("weekendExtraPercent", BookingService.WEEKEND_EXTRA_PERCENT);
        return body;
    }

    @Operation(summary = "Write a review (logged in)")
    @PostMapping("/halls/{id}/reviews")
    public ResponseEntity<Object> addReview(@PathVariable("id") Long id, @RequestBody ReviewRequest body, HttpSession session) {
        User user = currentUser(session);
        if (user == null) return loginNeeded();
        if (!hallRepository.existsById(id)) return error(HttpStatus.NOT_FOUND, "Hall not found");
        try {
            reviewService.add(user, id, body == null ? 0 : body.rating(), body == null ? null : body.comment());
        } catch (IllegalArgumentException | IllegalStateException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(new Message("Thank you for your review!"));
    }

    @Operation(summary = "Join the waitlist for a booked date (logged in)")
    @PostMapping("/halls/{id}/waitlist")
    public ResponseEntity<Object> joinWaitlist(@PathVariable("id") Long id, @RequestBody WaitlistRequest body, HttpSession session) {
        User user = currentUser(session);
        if (user == null) return loginNeeded();
        LocalDate date = body == null ? null : body.date();
        if (!hallRepository.existsById(id) || date == null || date.isBefore(LocalDate.now())) {
            return error(HttpStatus.BAD_REQUEST, "You can only join the waitlist for a future date");
        }
        if (bookingService.isHallAvailable(id, date)) {
            return ResponseEntity.ok(new Message("Good news: this date is free. You can book it now!"));
        }
        if (waitlistRepository.existsByUserIdAndHallIdAndEventDate(user.getId(), id, date)) {
            return ResponseEntity.ok(new Message("You are already on the waitlist for this date"));
        }
        Waitlist entry = new Waitlist();
        entry.setUserId(user.getId());
        entry.setHallId(id);
        entry.setEventDate(date);
        waitlistRepository.save(entry);
        return ResponseEntity.ok(new Message("You're on the waitlist. We'll notify you if this date becomes free."));
    }

    // ================= Bookings (logged in) =================
    @Operation(summary = "Request a booking")
    @PostMapping("/bookings")
    public ResponseEntity<Object> book(@RequestBody BookRequest body, HttpSession session, HttpServletRequest request) {
        User user = currentUser(session);
        if (user == null) return loginNeeded();
        if (body == null || body.hallId() == null || body.eventDate() == null || body.eventType() == null) {
            return error(HttpStatus.BAD_REQUEST, "Choose a hall, a date and an event type");
        }
        Hall hall = hallRepository.findById(body.hallId()).orElse(null);
        if (hall == null) return error(HttpStatus.NOT_FOUND, "Hall not found");
        if (body.eventDate().isBefore(LocalDate.now())) return error(HttpStatus.BAD_REQUEST, "Event date cannot be in the past");
        if (body.guests() < 1) return error(HttpStatus.BAD_REQUEST, "Guests must be at least 1");

        Booking booking = new Booking();
        booking.setEventDate(body.eventDate());
        booking.setEventType(body.eventType());
        booking.setGuests(body.guests());
        List<String> extras = bookingService.cleanAddOns(body.addOns());
        booking.setAddOns(extras.isEmpty() ? null : String.join(", ", extras));
        String coupon = body.couponCode();
        booking.setCouponCode(coupon == null || coupon.isBlank() ? null : coupon.trim().toUpperCase());
        String device = request.getRemoteAddr();
        if (booking.getCouponCode() != null
                && attempts.minutesBlocked("coupon", device, LoginAttemptService.MAX_COUPON_TRIES) > 0) {
            return error(HttpStatus.TOO_MANY_REQUESTS, "Too many wrong codes. Please book without a coupon or try again later.");
        }
        try {
            Booking saved = bookingService.createBooking(user, hall, booking);
            return ResponseEntity.status(HttpStatus.CREATED).body(info(saved));
        } catch (IllegalArgumentException | IllegalStateException e) {
            if (e instanceof BookingService.UnknownCouponException) {
                attempts.count("coupon", device);
            }
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @Operation(summary = "Your bookings, with what you can still do with each one")
    @GetMapping("/my/booking-list")
    public ResponseEntity<Object> myBookingList(HttpSession session) {
        User user = currentUser(session);
        if (user == null) return loginNeeded();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("bookings", bookingService.getBookingsForUser(user.getId()).stream().map(this::info).toList());
        body.put("fullRefundDays", BookingService.FULL_REFUND_DAYS);
        body.put("halfRefundDays", BookingService.HALF_REFUND_DAYS);
        body.put("rescheduleDays", BookingService.RESCHEDULE_MIN_DAYS);
        return ResponseEntity.ok(body);
    }

    @Operation(summary = "One booking (yours, or any booking for the admin)")
    @GetMapping("/bookings/{id}")
    public ResponseEntity<Object> booking(@PathVariable("id") Long id, HttpSession session) {
        User user = currentUser(session);
        if (user == null) return loginNeeded();
        Booking b = bookingService.getBooking(id);
        if (b == null || (!"ADMIN".equals(user.getRole()) && !b.getUser().getId().equals(user.getId()))) {
            return error(HttpStatus.NOT_FOUND, "Booking not found");
        }
        if ("PENDING".equals(b.getStatus()) || "APPROVED".equals(b.getStatus())) {
            b = bookingService.ensureTicketCode(b);
        }
        return ResponseEntity.ok(info(b));
    }

    @Operation(summary = "Pay for a booking (simulated): UPI, CARD or CASH")
    @PostMapping("/bookings/{id}/pay")
    public ResponseEntity<Object> pay(@PathVariable("id") Long id, @RequestBody PayRequest body, HttpSession session) {
        User user = currentUser(session);
        if (user == null) return loginNeeded();
        try {
            bookingService.pay(id, user.getId(), body == null || body.method() == null ? "" : body.method());
            return ResponseEntity.ok(info(bookingService.getBooking(id)));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @Operation(summary = "Cancel your booking (refund follows the policy)")
    @PostMapping("/bookings/{id}/cancel")
    public ResponseEntity<Object> cancel(@PathVariable("id") Long id, HttpSession session) {
        User user = currentUser(session);
        if (user == null) return loginNeeded();
        try {
            BookingService.RefundInfo refund = bookingService.cancelBooking(id, user.getId());
            return ResponseEntity.ok(refund);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @Operation(summary = "Move your booking to another date (once)")
    @PostMapping("/bookings/{id}/reschedule")
    public ResponseEntity<Object> reschedule(@PathVariable("id") Long id, @RequestBody RescheduleRequest body, HttpSession session) {
        User user = currentUser(session);
        if (user == null) return loginNeeded();
        if (body == null || body.newDate() == null) return error(HttpStatus.BAD_REQUEST, "Choose a new date");
        try {
            return ResponseEntity.ok(info(bookingService.reschedule(id, user.getId(), body.newDate())));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    // ================= Notifications and profile (logged in) =================
    @Operation(summary = "Your notifications (marks them as seen)")
    @GetMapping("/my/notifications")
    public ResponseEntity<Object> notifications(HttpSession session) {
        User user = currentUser(session);
        if (user == null) return loginNeeded();
        List<NotificationDto> list = notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(n -> new NotificationDto(n.getId(), n.getMessage(), n.getLink(), n.isSeen(), n.getCreatedAt())).toList();
        List<Notification> unseen = notificationRepository.findByUserIdAndSeenFalse(user.getId());
        unseen.forEach(n -> n.setSeen(true));
        notificationRepository.saveAll(unseen);
        return ResponseEntity.ok(list);
    }

    @Operation(summary = "Change your name and phone")
    @PutMapping("/my/profile")
    public ResponseEntity<Object> updateProfile(@RequestBody ProfileRequest body, HttpSession session) {
        User user = currentUser(session);
        if (user == null) return loginNeeded();
        String name = body == null || body.name() == null ? "" : body.name().trim();
        String phone = body == null || body.phone() == null ? "" : body.phone().replaceAll("\\D", "");
        if (name.isEmpty() || name.length() > 80) return error(HttpStatus.BAD_REQUEST, "Please enter your name");
        if (!phone.matches("\\d{10}")) return error(HttpStatus.BAD_REQUEST, "Phone must be 10 digits");
        User saved = userService.updateProfile(user.getId(), name, phone);
        session.setAttribute("user", saved);
        return ResponseEntity.ok(userDto(saved));
    }

    @Operation(summary = "Change your password")
    @PostMapping("/my/password")
    public ResponseEntity<Object> changePassword(@RequestBody PasswordRequest body, HttpSession session,
                                                 HttpServletRequest request) {
        User user = currentUser(session);
        if (user == null) return loginNeeded();
        String problem = PasswordRules.problem(body == null ? null : body.password(), user.getEmail());
        if (problem != null) return error(HttpStatus.BAD_REQUEST, problem);
        if (!body.password().equals(body.confirm())) return error(HttpStatus.BAD_REQUEST, "The two new passwords do not match");
        // Guessing the current password here counts like guessing it on the login page
        String device = request.getRemoteAddr();
        if (attempts.minutesBlocked("login", user.getEmail(), device) > 0) {
            return error(HttpStatus.TOO_MANY_REQUESTS, "Too many wrong attempts. Please try again in 15 minutes.");
        }
        attempts.failed("login", user.getEmail(), device);
        Optional<User> changed = userService.changePassword(user.getId(), body.current() == null ? "" : body.current(), body.password());
        if (changed.isEmpty()) return error(HttpStatus.BAD_REQUEST, "Your current password is wrong");
        attempts.succeeded("login", user.getEmail(), device);
        session.setAttribute("user", changed.get());     // this device stays logged in, all others are logged out
        return ResponseEntity.ok(new Message("Password changed. Other devices have been logged out."));
    }
}
