package com.college.hallbooking.controller;

import com.college.hallbooking.model.Booking;
import com.college.hallbooking.model.User;
import com.college.hallbooking.service.BookingService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ReceiptController {

    private final BookingService bookingService;

    public ReceiptController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // Booking receipt with a QR code. Only the customer or the admin can open it.
    @GetMapping("/bookings/{id}/receipt")
    public String receipt(@PathVariable("id") Long id, HttpSession session,
                          Model model, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        Booking booking = bookingService.getBooking(id);
        boolean isAdmin = "ADMIN".equals(user.getRole());
        if (booking == null || (!isAdmin && !booking.getUser().getId().equals(user.getId()))) {
            ra.addFlashAttribute("errorMessage", "Booking not found");
            return "redirect:/my-bookings";
        }
        if (!"PENDING".equals(booking.getStatus()) && !"APPROVED".equals(booking.getStatus())) {
            ra.addFlashAttribute("errorMessage", "This booking is no longer active, so it has no receipt.");
            return "redirect:/my-bookings";
        }
        model.addAttribute("booking", bookingService.ensureTicketCode(booking));
        return "receipt";
    }
}
