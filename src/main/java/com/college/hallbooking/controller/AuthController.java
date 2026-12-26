package com.college.hallbooking.controller;

import com.college.hallbooking.model.User;
import com.college.hallbooking.service.LoginAttemptService;
import com.college.hallbooking.service.PasswordRules;
import com.college.hallbooking.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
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
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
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

    // Shown on the "Forgot password" page. Set OFFICE_PHONE when hosting; empty = not shown
    @Value("${office.phone:}")
    private String officePhone;

    public AuthController(UserService userService, LoginAttemptService attempts) {
        this.userService = userService;
        this.attempts = attempts;
    }

    // The register form may fill in only these fields (never id or role)
    @InitBinder("user")
    public void onlyTheseFields(WebDataBinder binder) {
        binder.setAllowedFields("name", "email", "phone", "password");
    }

    private static String tooMany(long wait) {
        return "Too many wrong attempts. Please try again in " + wait + (wait == 1 ? " minute." : " minutes.");
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("user", new User());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("user") User user,
                           BindingResult result,
                           HttpServletRequest request,
                           RedirectAttributes ra) {
        String problem = PasswordRules.problem(user.getPassword(), user.getEmail());
        if (problem != null && !result.hasFieldErrors("password")) {
            result.rejectValue("password", "weak", problem);
        }
        if (result.hasErrors()) {
            return "register";
        }
        // One device cannot make hundreds of accounts
        String device = request.getRemoteAddr();
        long wait = attempts.minutesBlocked("register", device, LoginAttemptService.MAX_NEW_ACCOUNTS);
        if (wait > 0) {
            result.rejectValue("email", "tooMany", "Too many new accounts from this device. Please try again later.");
            return "register";
        }
        attempts.count("register", device);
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
            ra.addFlashAttribute("errorMessage", tooMany(wait));
            return "redirect:/login";
        }
        attempts.failed("login", account, device);      // counted first, taken back if the password is right
        Optional<User> user = userService.login(email, password);
        if (user.isEmpty()) {
            ra.addFlashAttribute("errorMessage", "Invalid email or password");
            return "redirect:/login";
        }
        attempts.succeeded("login", account, device);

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

    // ---------- Forgot password: needs a one-time code from the hall office ----------

    @GetMapping("/forgot-password")
    public String forgotForm(Model model) {
        model.addAttribute("officePhone", officePhone);
        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgot(@RequestParam("email") String email,
                         @RequestParam("code") String code,
                         @RequestParam("password") String password,
                         @RequestParam("confirm") String confirm,
                         HttpServletRequest request,
                         RedirectAttributes ra) {
        String account = email.trim().toLowerCase();
        String device = request.getRemoteAddr();
        long wait = attempts.minutesBlocked("reset", account, device);
        if (wait > 0) {
            ra.addFlashAttribute("errorMessage", tooMany(wait));
            return "redirect:/forgot-password";
        }
        String problem = PasswordRules.problem(password, email);
        if (problem != null) {
            ra.addFlashAttribute("errorMessage", problem);
            return "redirect:/forgot-password";
        }
        if (!password.equals(confirm)) {
            ra.addFlashAttribute("errorMessage", "The two passwords do not match");
            return "redirect:/forgot-password";
        }
        attempts.failed("reset", account, device);
        if (!userService.resetPassword(email, code, password)) {
            ra.addFlashAttribute("errorMessage", "This code is wrong or too old. Please ask the hall office for a new one.");
            return "redirect:/forgot-password";
        }
        attempts.succeeded("reset", account, device);
        ra.addFlashAttribute("successMessage", "Password changed! Please log in with your new password.");
        return "redirect:/login";
    }

    // Logging out is a button (POST with the safety token), so another website cannot log people out with a link
    @GetMapping("/logout")
    public String logoutPage(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        boolean loggedIn = session != null && session.getAttribute("user") != null;
        return loggedIn ? "logout" : "redirect:/";
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        SecurityContextHolder.clearContext();
        session.invalidate();
        return "redirect:/";
    }
}