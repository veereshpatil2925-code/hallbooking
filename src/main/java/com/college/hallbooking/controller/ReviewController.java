package com.college.hallbooking.controller;

import com.college.hallbooking.model.Hall;
import com.college.hallbooking.model.Review;
import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.HallRepository;
import com.college.hallbooking.repository.ReviewRepository;
import com.college.hallbooking.service.ReviewService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class ReviewController {

    private final HallRepository hallRepository;
    private final ReviewRepository reviewRepository;
    private final ReviewService reviewService;

    public ReviewController(HallRepository hallRepository, ReviewRepository reviewRepository,
                            ReviewService reviewService) {
        this.hallRepository = hallRepository;
        this.reviewRepository = reviewRepository;
        this.reviewService = reviewService;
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
        // The form is shown only to customers who had an event here and have not reviewed it yet
        if (model.getAttribute("currentUser") instanceof User user) {
            model.addAttribute("reviewBlock", reviewService.reviewBlock(user.getId(), hallId));
        }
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

        try {
            reviewService.add(user, hallId, rating, comment);
            ra.addFlashAttribute("successMessage", "Thank you for your review!");
        } catch (IllegalArgumentException | IllegalStateException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/reviews/" + hallId;
    }
}