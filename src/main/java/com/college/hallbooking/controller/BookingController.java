package com.college.hallbooking.controller;

import com.college.hallbooking.model.Booking;
import com.college.hallbooking.model.Hall;
import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.HallRepository;
import com.college.hallbooking.service.BookingService;
import com.college.hallbooking.service.LoginAttemptService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class BookingController {

    private final BookingService bookingService;
    private final HallRepository hallRepository;
    private final LoginAttemptService attempts;

    public BookingController(BookingService bookingService, HallRepository hallRepository, LoginAttemptService attempts) {
        this.bookingService = bookingService;
        this.hallRepository = hallRepository;
        this.attempts = attempts;
    }

    @GetMapping("/halls/{id}/book")
    public String bookForm(@PathVariable("id") Long id,
                           @RequestParam(value = "date", required = false)
                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                           HttpSession session, Model model) {
        if (session.getAttribute("user") == null) {
            return "redirect:/login";
        }
        Hall hall = hallRepository.findById(id).orElse(null);
        if (hall == null) {
            return "redirect:/";
        }
        model.addAttribute("hall", hall);
        model.addAttribute("today", LocalDate.now().toString());
        model.addAttribute("lastDay", LocalDate.now().plusDays(BookingService.MAX_DAYS_AHEAD).toString());
        model.addAttribute("addOns", BookingService.ADD_ONS);
        model.addAttribute("weekendExtra", BookingService.WEEKEND_EXTRA_PERCENT);
        model.addAttribute("festivalDates", bookingService.getFestivalDates(id));
        model.addAttribute("closedDates", bookingService.getClosedDates(id));
        // Date chosen on the hall's calendar
        if (date != null && !date.isBefore(LocalDate.now())) {
            model.addAttribute("presetDate", date.toString());
        }
        return "book-hall";
    }

    @PostMapping("/halls/{id}/book")
    public String book(@PathVariable("id") Long id,
                       @RequestParam("eventDate")
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate eventDate,
                       @RequestParam("eventType") String eventType,
                       @RequestParam("guests") int guests,
                       @RequestParam(value = "addOns", required = false) List<String> addOns,
                       @RequestParam(value = "couponCode", required = false) String couponCode,
                       HttpSession session,
                       HttpServletRequest request,
                       RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        Hall hall = hallRepository.findById(id).orElse(null);
        if (hall == null) {
            return "redirect:/";
        }
        String backToForm = "redirect:/halls/" + id + "/book";

        if (eventDate.isBefore(LocalDate.now())) {
            ra.addFlashAttribute("errorMessage", "Event date cannot be in the past");
            return backToForm;
        }
        if (guests < 1) {
            ra.addFlashAttribute("errorMessage", "Guests must be at least 1");
            return backToForm;
        }

        Booking booking = new Booking();
        booking.setEventDate(eventDate);
        booking.setEventType(eventType);
        booking.setGuests(guests);
        List<String> extras = bookingService.cleanAddOns(addOns);
        booking.setAddOns(extras.isEmpty() ? null : String.join(", ", extras));
        booking.setCouponCode(couponCode == null || couponCode.isBlank() ? null : couponCode.trim().toUpperCase());

        String device = request.getRemoteAddr();
        if (booking.getCouponCode() != null
                && attempts.minutesBlocked("coupon", device, LoginAttemptService.MAX_COUPON_TRIES) > 0) {
            ra.addFlashAttribute("errorMessage", "Too many wrong codes. Please book without a coupon or try again later.");
            return backToForm;
        }

        Booking saved;
        try {
            saved = bookingService.createBooking(user, hall, booking);
        } catch (IllegalArgumentException | IllegalStateException e) {
            if (e instanceof BookingService.UnknownCouponException) {
                attempts.count("coupon", device);
            }
            ra.addFlashAttribute("errorMessage", e.getMessage());
            return backToForm;
        }
        ra.addFlashAttribute("successMessage",
                "Booking request created! Complete the payment below.");
        return "redirect:/bookings/" + saved.getId() + "/pay";
    }

    @GetMapping("/my-bookings")
    public String myBookings(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        List<Booking> bookings = bookingService.getBookingsForUser(user.getId());
        // For each booking: can it be cancelled (and how much comes back), can it be moved?
        Map<Long, BookingService.RefundInfo> refunds = new HashMap<>();
        Map<Long, String> moveBlocks = new HashMap<>();
        for (Booking b : bookings) {
            if (bookingService.canCancel(b)) {
                refunds.put(b.getId(), bookingService.refundFor(b));
            }
            String block = bookingService.rescheduleBlock(b);
            moveBlocks.put(b.getId(), block == null ? "" : block);
        }
        model.addAttribute("bookings", bookings);
        model.addAttribute("refunds", refunds);
        model.addAttribute("moveBlocks", moveBlocks);
        model.addAttribute("fullRefundDays", BookingService.FULL_REFUND_DAYS);
        model.addAttribute("halfRefundDays", BookingService.HALF_REFUND_DAYS);
        model.addAttribute("rescheduleDays", BookingService.RESCHEDULE_MIN_DAYS);
        return "my-bookings";
    }

    @PostMapping("/my-bookings/{id}/cancel")
    public String cancel(@PathVariable("id") Long id, HttpSession session, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        try {
            BookingService.RefundInfo refund = bookingService.cancelBooking(id, user.getId());
            ra.addFlashAttribute("successMessage", refund.amount().signum() > 0
                    ? "Booking cancelled. Refund of Rs " + refund.amount().setScale(0, RoundingMode.HALF_UP) + " will be returned to you."
                    : "Booking cancelled.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/my-bookings";
    }

    // Change the date of a booking: page with the hall calendar
    @GetMapping("/my-bookings/{id}/reschedule")
    public String rescheduleForm(@PathVariable("id") Long id, HttpSession session, Model model, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        Booking booking = bookingService.getBooking(id);
        if (booking == null || !booking.getUser().getId().equals(user.getId())) {
            return "redirect:/my-bookings";
        }
        String block = bookingService.rescheduleBlock(booking);
        if (block != null) {
            ra.addFlashAttribute("errorMessage", block);
            return "redirect:/my-bookings";
        }
        Long hallId = booking.getHall().getId();
        model.addAttribute("booking", booking);
        model.addAttribute("today", LocalDate.now().toString());
        model.addAttribute("lastDay", LocalDate.now().plusDays(BookingService.MAX_DAYS_AHEAD).toString());
        model.addAttribute("bookedDates", bookingService.getBookedDates(hallId));
        model.addAttribute("closedDates", bookingService.getClosedDates(hallId));
        return "reschedule";
    }

    @PostMapping("/my-bookings/{id}/reschedule")
    public String reschedule(@PathVariable("id") Long id,
                             @RequestParam("newDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newDate,
                             HttpSession session, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        try {
            bookingService.reschedule(id, user.getId(), newDate);
            ra.addFlashAttribute("successMessage", "Your booking was moved to the new date. It is waiting for approval.");
            return "redirect:/my-bookings";
        } catch (IllegalArgumentException | IllegalStateException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/my-bookings/" + id + "/reschedule";
        }
    }
}
