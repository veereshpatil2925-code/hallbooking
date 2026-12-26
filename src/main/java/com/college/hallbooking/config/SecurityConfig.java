package com.college.hallbooking.config;

import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;

@Configuration
// Page helpers that run on every request (form protection and page access are in WebSecurityConfig)
public class SecurityConfig implements WebMvcConfigurer {

    private final UserRepository userRepository;

    public SecurityConfig(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 1. Reload the logged-in user from the database on every page, so name/role changes
        //    show at once, and a deleted account is logged out. If the password was changed on
        //    another device, this device is logged out too (it still remembers the old password).
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                HttpSession session = request.getSession(false);
                if (session == null || !(session.getAttribute("user") instanceof User old)) {
                    return true;
                }
                User fresh = userRepository.findById(old.getId()).orElse(null);
                if (fresh == null || !fresh.getPassword().equals(old.getPassword())) {
                    session.invalidate();
                    SecurityContextHolder.clearContext();
                } else {
                    session.setAttribute("user", fresh);
                }
                return true;
            }
        }).excludePathPatterns("/uploads/**", "/*.css", "/*.js", "/*.mp4", "/error");

        // 2. One central check: only the admin can open /admin pages
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                    throws IOException {
                HttpSession session = request.getSession(false);
                User user = session == null ? null : (User) session.getAttribute("user");
                if (user == null || !"ADMIN".equals(user.getRole())) {
                    response.sendRedirect(request.getContextPath() + "/login");
                    return false;
                }
                return true;
            }
        }).addPathPatterns("/admin", "/admin/**");
    }
}
