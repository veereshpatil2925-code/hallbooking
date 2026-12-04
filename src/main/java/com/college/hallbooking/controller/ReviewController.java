package com.college.hallbooking.controller;

import com.college.hallbooking.model.Hall;
import com.college.hallbooking.model.Review;
import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.HallRepository;
import com.college.hallbooking.repository.ReviewRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class ReviewController {

    private final HallRepository hallRepository;
    private final ReviewRepository reviewRepository;

    public ReviewController(HallRepository hallRepository, ReviewRepository reviewRepository) {
        this.hallRepository = hallRepository;
        this.reviewRepository = reviewRepository;
    }

    // Show the reviews of one hall
    @GetMapping("/reviews/{hallId}")
    public String showReviews(@PathVariable("hallId") Long hallId, Model model) {
        Hall hall = hallRepository.findById(hallId).orElse(null);
        if (hall == null) {
            return "redirect:/our-halls";
        }

        List<Review> reviews = reviewRepository.findByHallIdOrderByCreatedAtDesc(hallId);
        double average = reviews.stream().mapToInt(Review::getRating).average().orElse(0);

        model.addAttribute("hall", hall);
        model.addAttribute("reviews", reviews);
        model.addAttribute("average", average);
        return "reviews";
    }

    // Save a new review
    @PostMapping("/reviews/{hallId}")
    public String addReview(@PathVariable("hallId") Long hallId,
                            @RequestParam("rating") int rating,
                            @RequestParam("comment") String comment,
                            Model model,
                            RedirectAttributes ra) {

        // Only logged-in users can write a review
        if (!(model.getAttribute("currentUser") instanceof User user)) {
            return "redirect:/login";
        }
        if (!hallRepository.existsById(hallId)) {
            return "redirect:/our-halls";
        }

        String text = comment.trim();
        if (rating < 1 || rating > 5 || text.isEmpty() || text.length() > 500) {
            ra.addFlashAttribute("errorMessage", "Choose 1 to 5 stars and write a short comment.");
            return "redirect:/reviews/" + hallId;
        }

        Review review = new Review();
        review.setHallId(hallId);
        review.setUserName(user.getName());
        review.setRating(rating);
        review.setComment(text);
        reviewRepository.save(review);

        ra.addFlashAttribute("successMessage", "Thank you for your review!");
        return "redirect:/reviews/" + hallId;
    }
}