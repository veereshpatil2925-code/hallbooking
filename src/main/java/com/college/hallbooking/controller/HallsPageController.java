package com.college.hallbooking.controller;

import com.college.hallbooking.repository.HallRepository;
import com.college.hallbooking.repository.ReviewRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.HashMap;
import java.util.Map;

@Controller
public class HallsPageController {

    private final HallRepository hallRepository;
    private final ReviewRepository reviewRepository;

    public HallsPageController(HallRepository hallRepository, ReviewRepository reviewRepository) {
        this.hallRepository = hallRepository;
        this.reviewRepository = reviewRepository;
    }

    // Opens the halls page at http://localhost:8080/our-halls
    @GetMapping("/our-halls")
    public String ourHalls(Model model) {
        // Average stars and number of reviews for each hall
        Map<Long, Double> avgRating = new HashMap<>();
        Map<Long, Long> reviewCount = new HashMap<>();
        for (Object[] row : reviewRepository.ratingSummary()) {
            Long hallId = ((Number) row[0]).longValue();
            avgRating.put(hallId, ((Number) row[1]).doubleValue());
            reviewCount.put(hallId, ((Number) row[2]).longValue());
        }

        model.addAttribute("halls", hallRepository.findAll());
        model.addAttribute("avgRating", avgRating);
        model.addAttribute("reviewCount", reviewCount);
        return "halls";
    }
}
