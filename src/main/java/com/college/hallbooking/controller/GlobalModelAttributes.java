package com.college.hallbooking.controller;

import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.NotificationRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAttributes {

    private final NotificationRepository notificationRepository;

    public GlobalModelAttributes(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    // Makes the logged-in user available as ${currentUser} on every page
    @ModelAttribute("currentUser")
    public User currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);     // false = do not make a session for every visitor
        return session == null ? null : (User) session.getAttribute("user");
    }

    // Number of new notifications, shown on the bell
    @ModelAttribute("unreadCount")
    public long unreadCount(HttpServletRequest request) {
        User user = currentUser(request);
        return user == null ? 0 : notificationRepository.countByUserIdAndSeenFalse(user.getId());
    }
}
