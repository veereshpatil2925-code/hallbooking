package com.college.hallbooking.service;

import com.college.hallbooking.model.Review;
import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.BookingRepository;
import com.college.hallbooking.repository.ReviewRepository;
import com.college.hallbooking.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

// Reviews can be trusted only if they come from real customers:
// you need an approved booking whose day has come, and you can review each hall once.
@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;

    public ReviewService(ReviewRepository reviewRepository, BookingRepository bookingRepository,
                         UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
    }

    // Why this customer cannot review this hall, or null if they can
    public String reviewBlock(Long userId, Long hallId) {
        if (!bookingRepository.existsByUserIdAndHallIdAndStatusAndEventDateLessThanEqual(
                userId, hallId, "APPROVED", LocalDate.now())) {
            return "You can write a review after your event at this hall.";
        }
        if (reviewRepository.existsByUserIdAndHallId(userId, hallId)) {
            return "You have already reviewed this hall. Thank you!";
        }
        return null;
    }

    // Saves the review. The customer's row is locked first, so pressing the button twice makes only one review.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void add(User user, Long hallId, int rating, String comment) {
        String text = comment == null ? "" : comment.trim();
        if (rating < 1 || rating > 5 || text.isEmpty() || text.length() > 500) {
            throw new IllegalArgumentException("Choose 1 to 5 stars and write a short comment.");
        }
        userRepository.lockById(user.getId());
        String block = reviewBlock(user.getId(), hallId);
        if (block != null) {
            throw new IllegalStateException(block);
        }
        Review review = new Review();
        review.setHallId(hallId);
        review.setUserId(user.getId());
        review.setUserName(user.getName());
        review.setRating(rating);
        review.setComment(text);
        reviewRepository.save(review);
    }
}
