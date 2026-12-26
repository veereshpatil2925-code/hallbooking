package com.college.hallbooking.repository;

import com.college.hallbooking.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    // All admin accounts (they get a notification for new bookings)
    java.util.List<User> findByRole(String role);

    // Locks this customer's row, so two requests of the same customer are handled one after the other
    @Query(value = "SELECT * FROM users WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<User> lockById(@Param("id") Long id);
}