package com.college.hallbooking.controller;

import com.college.hallbooking.model.Booking;
import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.BookingRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Controller
public class CheckInController {

    private final BookingRepository bookingRepository;

    public CheckInController(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    private boolean isAdmin(HttpSession session) {
        User user = (User) session.getAttribute("user");
        return user != null && "ADMIN".equals(user.getRole());
    }

    // Page where the admin can type a ticket code
    @GetMapping("/admin/check-in")
    public String checkInHome(@RequestParam(value = "code", required = false) String code,
                              HttpSession session) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        if (code != null && !code.isBlank()) {
            return "redirect:/admin/check-in/" + code.trim().toUpperCase();
        }
        return "check-in";
    }

    // Page opened by scanning the QR code on a receipt
    @GetMapping("/admin/check-in/{code}")
    public String showTicket(@PathVariable("code") String code, HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        Booking booking = bookingRepository.findByTicketCode(code.toUpperCase()).orElse(null);
        model.addAttribute("code", code.toUpperCase());
        model.addAttribute("booking", booking);
        if (booking != null) {
            boolean approved = "APPROVED".equals(booking.getStatus());
            boolean today = booking.getEventDate().equals(LocalDate.now());
            model.addAttribute("approved", approved);
            model.addAttribute("isToday", today);
            model.addAttribute("canCheckIn", approved && today && booking.getCheckedInAt() == null);
        }
        return "check-in";
    }

    // Mark the customer as arrived
    @PostMapping("/admin/check-in/{code}")
    public String checkIn(@PathVariable("code") String code, HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        Booking booking = bookingRepository.findByTicketCode(code.toUpperCase()).orElse(null);
        if (booking == null) {
            ra.addFlashAttribute("errorMessage", "Ticket not found");
        } else if (!"APPROVED".equals(booking.getStatus())) {
            ra.addFlashAttribute("errorMessage", "Only approved bookings can be checked in");
        } else if (!booking.getEventDate().equals(LocalDate.now())) {
            ra.addFlashAttribute("errorMessage", "This booking is not for today");
        } else if (booking.getCheckedInAt() != null) {
            ra.addFlashAttribute("errorMessage", "Already checked in");
        } else {
            booking.setCheckedInAt(LocalDateTime.now());
            bookingRepository.save(booking);
            ra.addFlashAttribute("successMessage", "Checked in successfully");
        }
        return "redirect:/admin/check-in/" + code.toUpperCase();
    }
}
