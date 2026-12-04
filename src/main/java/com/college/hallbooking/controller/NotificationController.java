package com.college.hallbooking.controller;

import com.college.hallbooking.model.Notification;
import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.NotificationRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class NotificationController {

    private final NotificationRepository notificationRepository;

    public NotificationController(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @GetMapping("/notifications")
    public String notifications(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        List<Notification> list = notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(user.getId());

        // Remember which ones are new, then mark everything as seen
        Set<Long> unreadIds = list.stream().filter(n -> !n.isSeen()).map(Notification::getId).collect(Collectors.toSet());
        List<Notification> unseen = notificationRepository.findByUserIdAndSeenFalse(user.getId());
        unseen.forEach(n -> n.setSeen(true));
        notificationRepository.saveAll(unseen);

        model.addAttribute("notifications", list);
        model.addAttribute("unreadIds", unreadIds);
        model.addAttribute("unreadCount", 0L);
        return "notifications";
    }
}
