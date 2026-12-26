package com.college.hallbooking.controller;

import com.college.hallbooking.model.User;
import com.college.hallbooking.service.ResetCodeService;
import com.college.hallbooking.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

// Admin: help a customer who forgot the password, with a one-time code
@Controller
public class AdminResetController {

    private final UserService userService;

    public AdminResetController(UserService userService) {
        this.userService = userService;
    }

    private boolean isAdmin(HttpSession session) {
        User user = (User) session.getAttribute("user");
        return user != null && "ADMIN".equals(user.getRole());
    }

    @GetMapping("/admin/reset-code")
    public String page(HttpSession session) {
        return isAdmin(session) ? "admin-reset-code" : "redirect:/login";
    }

    // Makes the code and shows it once. It is not saved anywhere as readable text.
    @PostMapping("/admin/reset-code")
    public String create(@RequestParam("email") String email, HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        Optional<UserService.ResetCode> made = userService.createResetCode(email);
        if (made.isEmpty()) {
            model.addAttribute("errorMessage", "No customer has this email");
        } else {
            model.addAttribute("customer", made.get().customer());
            model.addAttribute("code", made.get().code());
            model.addAttribute("minutes", ResetCodeService.VALID_FOR.toMinutes());
        }
        return "admin-reset-code";
    }
}
