package com.college.hallbooking.controller;

import com.college.hallbooking.model.User;
import com.college.hallbooking.service.LoginAttemptService;
import com.college.hallbooking.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
public class AuthController {

    // Keeps the Spring Security login in the user's session
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    private final UserService userService;
    private final LoginAttemptService attempts;

    public AuthController(UserService userService, LoginAttemptService attempts) {
        this.userService = userService;
        this.attempts = attempts;
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("user", new User());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("user") User user,
                           BindingResult result,
                           RedirectAttributes ra) {
        if (result.hasErrors()) {
            return "register";
        }
        try {
            userService.register(user);
        } catch (IllegalStateException e) {
            result.rejectValue("email", "duplicate", e.getMessage());
            return "register";
        }
        ra.addFlashAttribute("successMessage", "Registration successful! Please log in.");
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginForm() {
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam("email") String email,
                        @RequestParam("password") String password,
                        HttpServletRequest request,
                        HttpServletResponse response,
                        HttpSession session,
                        RedirectAttributes ra) {
        String account = email.trim().toLowerCase();
        String device = request.getRemoteAddr();
        long wait = attempts.minutesBlocked("login", account, device);
        if (wait > 0) {
            ra.addFlashAttribute("errorMessage",
                    "Too many wrong attempts. Please try again in " + wait + (wait == 1 ? " minute." : " minutes."));
            return "redirect:/login";
        }
        Optional<User> user = userService.login(email, password);
        if (user.isEmpty()) {
            attempts.failed("login", account, device);
            ra.addFlashAttribute("errorMessage", "Invalid email or password");
            return "redirect:/login";
        }
        attempts.succeeded("login", account);

        // Fresh session ID after login (stops session fixation)
        request.changeSessionId();
        session.setAttribute("user", user.get());

        // Tell Spring Security who is logged in and their role (ROLE_USER or ROLE_ADMIN)
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                user.get().getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + user.get().getRole())));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        return "ADMIN".equals(user.get().getRole()) ? "redirect:/admin" : "redirect:/";
    }

    @GetMapping("/forgot-password")
    public String forgotForm() {
        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgot(@RequestParam("email") String email,
                         @RequestParam("phone") String phone,
                         @RequestParam("password") String password,
                         @RequestParam("confirm") String confirm,
                         HttpServletRequest request,
                         RedirectAttributes ra) {
        String account = email.trim().toLowerCase();
        String device = request.getRemoteAddr();
        long wait = attempts.minutesBlocked("reset", account, device);
        if (wait > 0) {
            ra.addFlashAttribute("errorMessage",
                    "Too many wrong attempts. Please try again in " + wait + (wait == 1 ? " minute." : " minutes."));
            return "redirect:/forgot-password";
        }
        if (password.length() < 6) {
            ra.addFlashAttribute("errorMessage", "New password must be at least 6 characters");
            return "redirect:/forgot-password";
        }
        if (!password.equals(confirm)) {
            ra.addFlashAttribute("errorMessage", "The two passwords do not match");
            return "redirect:/forgot-password";
        }
        if (!userService.resetPassword(email, phone, password)) {
            attempts.failed("reset", account, device);
            ra.addFlashAttribute("errorMessage", "Email and phone number do not match our records");
            return "redirect:/forgot-password";
        }
        attempts.succeeded("reset", account);
        ra.addFlashAttribute("successMessage", "Password changed! Please log in with your new password.");
        return "redirect:/login";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        SecurityContextHolder.clearContext();
        session.invalidate();
        return "redirect:/";
    }
}