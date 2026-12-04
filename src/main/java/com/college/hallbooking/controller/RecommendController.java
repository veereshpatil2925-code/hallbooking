package com.college.hallbooking.controller;

import com.college.hallbooking.model.Hall;
import com.college.hallbooking.model.Review;
import com.college.hallbooking.repository.HallRepository;
import com.college.hallbooking.repository.ReviewRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Controller
public class RecommendController {

    // One suggested hall, its match score out of 100, and why it was chosen
    public record Match(Hall hall, int score, List<String> reasons) {}

    // Words that suggest a hall suits each event type
    private static final Map<String, List<String>> EVENT_WORDS = Map.of(
            "Wedding", List.of("wedding", "marriage", "reception", "grand", "stage"),
            "Reception", List.of("reception", "wedding", "grand", "stage", "dining"),
            "Engagement", List.of("engagement", "small", "compact", "banquet"),
            "Birthday", List.of("birthday", "small", "compact", "party", "banquet"),
            "Corporate", List.of("corporate", "conference", "projector", "wi-fi", "meeting"),
            "Other", List.of()
    );

    private final HallRepository hallRepository;
    private final ReviewRepository reviewRepository;

    public RecommendController(HallRepository hallRepository, ReviewRepository reviewRepository) {
        this.hallRepository = hallRepository;
        this.reviewRepository = reviewRepository;
    }

    @GetMapping("/recommend")
    public String recommend(@RequestParam(name = "event", required = false) String event,
                            @RequestParam(name = "guests", required = false) Integer guests,
                            @RequestParam(name = "budget", required = false) Double budget,
                            Model model) {

        model.addAttribute("events", EVENT_WORDS.keySet().stream().sorted().toList());
        model.addAttribute("event", event);
        model.addAttribute("guests", guests);
        model.addAttribute("budget", budget);

        boolean searched = event != null && EVENT_WORDS.containsKey(event)
                && guests != null && guests > 0
                && budget != null && budget > 0;
        model.addAttribute("searched", searched);

        List<Match> matches = new ArrayList<>();
        if (searched) {
            for (Hall hall : hallRepository.findAll()) {
                // Skip halls that are too small or cost more than the budget
                if (hall.getCapacity() < guests || hall.getPricePerDay().doubleValue() > budget) {
                    continue;
                }
                matches.add(score(hall, event, guests, budget));
            }
            matches.sort(Comparator.comparingInt(Match::score).reversed());
        }
        model.addAttribute("matches", matches.stream().limit(3).toList());
        return "recommend";
    }

    private Match score(Hall hall, String event, int guests, double budget) {
        List<String> reasons = new ArrayList<>();
        double points = 0;

        // 1. Event type: up to 35 points
        String about = ((hall.getName() == null ? "" : hall.getName()) + " "
                + (hall.getDescription() == null ? "" : hall.getDescription())).toLowerCase();
        boolean suits = EVENT_WORDS.get(event).stream().anyMatch(about::contains);
        if (suits) {
            points += 35;
            reasons.add("Good for a " + event.toLowerCase());
        } else {
            points += 10;
        }

        // 2. Size: up to 30 points (less empty space is better)
        double filled = (double) guests / hall.getCapacity();
        points += 30 * filled;
        reasons.add(filled >= 0.6
                ? "Right size for " + guests + " guests"
                : "Fits " + guests + " guests (room for " + hall.getCapacity() + ")");

        // 3. Budget: up to 25 points (more money saved is better)
        double saved = 1 - hall.getPricePerDay().doubleValue() / budget;
        points += 10 + 15 * saved;
        reasons.add(saved >= 0.2 ? "Well within your budget" : "Within your budget");

        // 4. Customer reviews: up to 10 points
        double stars = reviewRepository.findByHallIdOrderByCreatedAtDesc(hall.getId())
                .stream().mapToInt(Review::getRating).average().orElse(0);
        if (stars > 0) {
            points += stars * 2;
            reasons.add("Rated " + String.format("%.1f", stars) + " out of 5 by customers");
        }

        return new Match(hall, (int) Math.min(100, Math.round(points)), reasons);
    }
}
