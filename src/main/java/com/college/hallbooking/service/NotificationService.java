package com.college.hallbooking.service;

import com.college.hallbooking.model.Notification;
import com.college.hallbooking.repository.NotificationRepository;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    // Send a message that appears under the bell
    public void send(Long userId, String message, String link) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setMessage(message.length() > 300 ? message.substring(0, 300) : message);
        n.setLink(link);
        notificationRepository.save(n);
    }
}
