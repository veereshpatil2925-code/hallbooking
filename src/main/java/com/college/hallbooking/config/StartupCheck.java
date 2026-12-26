package com.college.hallbooking.config;

import com.college.hallbooking.repository.BookingRepository;
import com.college.hallbooking.repository.ReviewRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/**
 * Runs just before the website opens and reads one booking and one review.
 * If the database is missing a column that the code needs, this fails and the app does not start.
 * The hosting company then keeps the old version running, which is better than a website that
 * opens but shows errors on the hall and booking pages.
 */
@Component
public class StartupCheck {

    private final BookingRepository bookingRepository;
    private final ReviewRepository reviewRepository;

    public StartupCheck(BookingRepository bookingRepository, ReviewRepository reviewRepository) {
        this.bookingRepository = bookingRepository;
        this.reviewRepository = reviewRepository;
    }

    @PostConstruct
    public void readTheTables() {
        bookingRepository.findAll(PageRequest.of(0, 1));
        reviewRepository.findAll(PageRequest.of(0, 1));
    }
}
