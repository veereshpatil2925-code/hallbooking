package com.college.hallbooking.repository;

import com.college.hallbooking.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    // All admin accounts (they get a notification for new bookings)
    java.util.List<User> findByRole(String role);
}