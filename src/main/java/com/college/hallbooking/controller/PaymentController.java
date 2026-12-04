package com.college.hallbooking.controller;

import com.college.hallbooking.model.Booking;
import com.college.hallbooking.model.User;
import com.college.hallbooking.service.BookingService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PaymentController {

    private final BookingService bookingService;

    public PaymentController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/bookings/{id}/pay")
    public String payForm(@PathVariable("id") Long id, HttpSession session,
                          Model model, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        Booking booking = bookingService.getBooking(id);
        if (booking == null || !booking.getUser().getId().equals(user.getId())) {
            return "redirect:/my-bookings";
        }
        if (booking.getStatus().equals("CANCELLED") || booking.getStatus().equals("REJECTED")
                || "PAID".equals(booking.getPaymentStatus())) {
            ra.addFlashAttribute("errorMessage", "No payment is needed for this booking");
            return "redirect:/my-bookings";
        }
        model.addAttribute("booking", booking);
        return "pay";
    }

    @PostMapping("/bookings/{id}/pay")
    public String pay(@PathVariable("id") Long id,
                      @RequestParam("method") String method,
                      HttpSession session,
                      RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        try {
            bookingService.pay(id, user.getId(), method);
        } catch (IllegalArgumentException | IllegalStateException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/my-bookings";
        }
        if (method.equals("CASH")) {
            ra.addFlashAttribute("successMessage",
                    "Booking confirmed. Please pay at the venue on the event day.");
        } else {
            ra.addFlashAttribute("successMessage",
                    "Payment successful! Your booking is awaiting admin approval.");
        }
        return "redirect:/my-bookings";
    }
}