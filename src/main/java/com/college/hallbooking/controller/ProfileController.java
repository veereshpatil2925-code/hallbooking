package com.college.hallbooking.controller;

import com.college.hallbooking.model.User;
import com.college.hallbooking.service.LoginAttemptService;
import com.college.hallbooking.service.PasswordRules;
import com.college.hallbooking.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
public class ProfileController {

    private final UserService userService;
    private final LoginAttemptService attempts;

    public ProfileController(UserService userService, LoginAttemptService attempts) {
        this.userService = userService;
        this.attempts = attempts;
    }

    @GetMapping("/profile")
    public String profile(HttpSession session) {
        if (session.getAttribute("user") == null) {
            return "redirect:/login";
        }
        return "profile";
    }

    // Change name and phone
    @PostMapping("/profile")
    public String update(@RequestParam("name") String name,
                         @RequestParam("phone") String phone,
                         HttpSession session, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        String cleanName = name.trim();
        String cleanPhone = phone.replaceAll("\\D", "");
        if (cleanName.isEmpty() || cleanName.length() > 80) {
            ra.addFlashAttribute("errorMessage", "Please enter your name");
            return "redirect:/profile";
        }
        if (!cleanPhone.matches("\\d{10}")) {
            ra.addFlashAttribute("errorMessage", "Phone must be 10 digits");
            return "redirect:/profile";
        }
        User saved = userService.updateProfile(user.getId(), cleanName, cleanPhone);
        session.setAttribute("user", saved);
        ra.addFlashAttribute("successMessage", "Profile updated");
        return "redirect:/profile";
    }

    // Change password (needs the current password)
    @PostMapping("/profile/password")
    public String changePassword(@RequestParam("current") String current,
                                 @RequestParam("password") String password,
                                 @RequestParam("confirm") String confirm,
                                 HttpServletRequest request, HttpSession session, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        String problem = PasswordRules.problem(password, user.getEmail());
        if (problem != null) {
            ra.addFlashAttribute("errorMessage", problem);
            return "redirect:/profile";
        }
        if (!password.equals(confirm)) {
            ra.addFlashAttribute("errorMessage", "The two new passwords do not match");
            return "redirect:/profile";
        }
        // Guessing the current password here counts like guessing it on the login page
        String device = request.getRemoteAddr();
        if (attempts.minutesBlocked("login", user.getEmail(), device) > 0) {
            ra.addFlashAttribute("errorMessage", "Too many wrong attempts. Please try again in 15 minutes.");
            return "redirect:/profile";
        }
        attempts.failed("login", user.getEmail(), device);
        Optional<User> changed = userService.changePassword(user.getId(), current, password);
        if (changed.isEmpty()) {
            ra.addFlashAttribute("errorMessage", "Your current password is wrong");
            return "redirect:/profile";
        }
        attempts.succeeded("login", user.getEmail(), device);
        session.setAttribute("user", changed.get());     // this device stays logged in, all others are logged out
        ra.addFlashAttribute("successMessage", "Password changed. Other devices have been logged out.");
        return "redirect:/profile";
    }
}
