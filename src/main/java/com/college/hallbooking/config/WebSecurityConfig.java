package com.college.hallbooking.config;

import com.college.hallbooking.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

// Spring Security: who may open which pages, and protection for every form (CSRF).
// Logging in is done by AuthController (it also counts wrong attempts), which tells Spring Security the role.
@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Only the admin
                .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                // Only logged-in people
                .requestMatchers("/halls/*/book", "/halls/*/waitlist",
                        "/my-bookings", "/my-bookings/**", "/bookings/**",
                        "/profile", "/profile/**", "/notifications", "/notifications/**",
                        "/api/v1/my/**", "/api/v1/bookings", "/api/v1/bookings/**").authenticated()
                // Everything else (home, halls, login, register, API docs, pictures...) is public
                .anyRequest().permitAll())

            // Not logged in: pages go to the login page, the API answers 401 in JSON
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, e) -> {
                    if (request.getRequestURI().startsWith("/api/")) {
                        response.setStatus(401);
                        response.setContentType("application/json");
                        response.getWriter().write("{\"status\":401,\"message\":\"Please log in on the website first\"}");
                    } else {
                        response.sendRedirect(request.getContextPath() + "/login");
                    }
                })
                // Old form (page open too long) -> friendly 403 page; wrong role -> login page
                .accessDeniedHandler((request, response, e) -> {
                    if (request.getRequestURI().startsWith("/api/")) {
                        response.setStatus(403);
                        response.setContentType("application/json");
                        response.getWriter().write(e instanceof CsrfException
                                ? "{\"status\":403,\"message\":\"Your session expired. Please refresh the page.\"}"
                                : "{\"status\":403,\"message\":\"You are not allowed to do this\"}");
                    } else if (e instanceof CsrfException) {
                        response.sendError(403);
                    } else {
                        response.sendRedirect(request.getContextPath() + "/login");
                    }
                }))

            // CSRF protection for both the old forms and the React app:
            // the React app reads the XSRF-TOKEN cookie and sends it back in the X-XSRF-TOKEN header
            .csrf(csrf -> csrf.spa())

            // We use our own login page and logout button
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())
            .logout(logout -> logout.disable())

            // Let the browser keep pictures and styles (our NoCacheConfig handles private pages)
            .headers(headers -> headers
                .cacheControl(cache -> cache.disable())
                .frameOptions(frame -> frame.sameOrigin())
                // Other websites cannot put our pages in a frame, change where our links go, or load plugins
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                        "frame-ancestors 'self'; base-uri 'self'; object-src 'none'"))
                // Other websites see only our site name, not the full page address
                .referrerPolicy(ref -> ref.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)));
        return http.build();
    }

    // Lets Spring Security look people up by email (also stops it making a default test user)
    @Bean
    public UserDetailsService userDetailsService(UserRepository userRepository) {
        return email -> userRepository.findByEmail(email)
                .map(u -> org.springframework.security.core.userdetails.User
                        .withUsername(u.getEmail())
                        .password(u.getPassword())
                        .roles(u.getRole())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("No account for " + email));
    }
}
