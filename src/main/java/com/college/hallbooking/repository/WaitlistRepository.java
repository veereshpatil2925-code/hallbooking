package com.college.hallbooking.repository;

import com.college.hallbooking.model.Waitlist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface WaitlistRepository extends JpaRepository<Waitlist, Long> {

    boolean existsByUserIdAndHallIdAndEventDate(Long userId, Long hallId, LocalDate eventDate);

    // Everyone waiting for this hall on this date, first come first
    List<Waitlist> findByHallIdAndEventDateOrderByCreatedAtAsc(Long hallId, LocalDate eventDate);
}
