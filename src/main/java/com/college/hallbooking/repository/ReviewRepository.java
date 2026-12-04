package com.college.hallbooking.repository;

import com.college.hallbooking.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    // All reviews of one hall, newest first
    List<Review> findByHallIdOrderByCreatedAtDesc(Long hallId);

    // For every hall: [hallId, average stars, number of reviews]
    @Query("select r.hallId, avg(r.rating), count(r) from Review r group by r.hallId")
    List<Object[]> ratingSummary();
}