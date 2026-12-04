package com.college.hallbooking.controller;

import com.college.hallbooking.model.User;
import com.college.hallbooking.model.Waitlist;
import com.college.hallbooking.repository.HallRepository;
import com.college.hallbooking.repository.WaitlistRepository;
import com.college.hallbooking.service.BookingService;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
public class WaitlistController {

    private final WaitlistRepository waitlistRepository;
    private final HallRepository hallRepository;
    private final BookingService bookingService;

    public WaitlistController(WaitlistRepository waitlistRepository, HallRepository hallRepository,
                              BookingService bookingService) {
        this.waitlistRepository = waitlistRepository;
        this.hallRepository = hallRepository;
        this.bookingService = bookingService;
    }

    // Join the waitlist for a booked date
    @PostMapping("/halls/{id}/waitlist")
    public String join(@PathVariable("id") Long hallId,
                       @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       HttpSession session, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        String back = "redirect:/halls/" + hallId + "?date=" + date;
        if (!hallRepository.existsById(hallId) || date.isBefore(LocalDate.now())) {
            ra.addFlashAttribute("errorMessage", "You can only join the waitlist for a future date");
            return back;
        }
        if (bookingService.isHallAvailable(hallId, date)) {
            ra.addFlashAttribute("successMessage", "Good news: this date is free. You can book it now!");
            return back;
        }
        if (waitlistRepository.existsByUserIdAndHallIdAndEventDate(user.getId(), hallId, date)) {
            ra.addFlashAttribute("successMessage", "You are already on the waitlist for this date");
            return back;
        }
        Waitlist entry = new Waitlist();
        entry.setUserId(user.getId());
        entry.setHallId(hallId);
        entry.setEventDate(date);
        waitlistRepository.save(entry);
        ra.addFlashAttribute("successMessage",
                "You're on the waitlist. We'll notify you under the bell if this date becomes free.");
        return back;
    }
}
