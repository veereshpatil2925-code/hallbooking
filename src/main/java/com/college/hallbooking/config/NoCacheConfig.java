package com.college.hallbooking.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class NoCacheConfig implements WebMvcConfigurer {

    // While someone is logged in, the browser must not keep copies of the pages.
    // After Logout, pressing Back then asks the server again and goes to Login
    // instead of showing old private pages.
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                var session = request.getSession(false);
                boolean loggedIn = session != null && session.getAttribute("user") != null;
                String path = request.getRequestURI();
                if (loggedIn || path.startsWith("/admin") || path.startsWith("/my-bookings")
                        || path.startsWith("/bookings") || path.startsWith("/profile")
                        || path.startsWith("/notifications") || path.equals("/logout")) {
                    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
                    response.setHeader("Pragma", "no-cache");
                    response.setDateHeader("Expires", 0);
                }
                return true;
            }
        }).excludePathPatterns("/uploads/**", "/*.css", "/*.js", "/*.mp4");
    }
}
