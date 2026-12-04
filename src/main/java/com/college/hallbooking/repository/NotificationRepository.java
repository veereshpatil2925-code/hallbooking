package com.college.hallbooking.repository;

import com.college.hallbooking.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    // Newest 50 messages for one user
    List<Notification> findTop50ByUserIdOrderByCreatedAtDesc(Long userId);

    // Number shown on the bell
    long countByUserIdAndSeenFalse(Long userId);

    List<Notification> findByUserIdAndSeenFalse(Long userId);
}
