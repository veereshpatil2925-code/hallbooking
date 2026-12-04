package com.college.hallbooking.controller;

import com.college.hallbooking.model.User;
import com.college.hallbooking.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ProfileController {

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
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
                                 HttpSession session, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        if (password.length() < 6) {
            ra.addFlashAttribute("errorMessage", "New password must be at least 6 characters");
        } else if (!password.equals(confirm)) {
            ra.addFlashAttribute("errorMessage", "The two new passwords do not match");
        } else if (!userService.changePassword(user.getId(), current, password)) {
            ra.addFlashAttribute("errorMessage", "Your current password is wrong");
        } else {
            ra.addFlashAttribute("successMessage", "Password changed");
        }
        return "redirect:/profile";
    }
}
