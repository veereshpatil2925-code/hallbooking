package com.college.hallbooking.controller;

import com.college.hallbooking.model.Hall;
import com.college.hallbooking.model.HallPhoto;
import com.college.hallbooking.repository.HallPhotoRepository;
import com.college.hallbooking.repository.HallRepository;
import com.college.hallbooking.service.BookingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Controller
public class HallController {

    private final HallRepository hallRepository;
    private final BookingService bookingService;
    private final HallPhotoRepository photoRepository;

    public HallController(HallRepository hallRepository, BookingService bookingService,
                          HallPhotoRepository photoRepository) {
        this.hallRepository = hallRepository;
        this.bookingService = bookingService;
        this.photoRepository = photoRepository;
    }

    // The main website is now the React app (src/main/resources/static/app)
    @GetMapping("/")
    public String home() {
        return "redirect:/app/index.html";
    }

    // The old Thymeleaf home page is still available here
    @GetMapping("/classic")
    public String classicHome(Model model) {
        model.addAttribute("halls", hallRepository.findAll());
        return "index";
    }

    @GetMapping("/halls/{id}")
    public String details(@PathVariable("id") Long id,
                          @RequestParam(value = "date", required = false)
                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                          Model model) {
        Hall hall = hallRepository.findById(id).orElse(null);
        if (hall == null) {
            return "redirect:/";
        }
        model.addAttribute("hall", hall);

        // Gallery: cover photo first, then the rest
        List<HallPhoto> photos = new ArrayList<>(photoRepository.findByHallIdAndPanoramaOrderByIdAsc(id, false));
        photos.sort((a, b) -> Boolean.compare(!a.getUrl().equals(hall.getImageUrl()), !b.getUrl().equals(hall.getImageUrl())));
        model.addAttribute("photos", photos);
        model.addAttribute("panoramas", photoRepository.findByHallIdAndPanoramaOrderByIdAsc(id, true));
        model.addAttribute("today", LocalDate.now().toString());
        model.addAttribute("bookedDates", bookingService.getBookedDates(id));
        model.addAttribute("closedDates", bookingService.getClosedDates(id));
        model.addAttribute("festivalDates", bookingService.getFestivalDates(id).keySet());
        if (date != null) {
            model.addAttribute("checkedDate", date);
            model.addAttribute("available", bookingService.isHallAvailable(id, date));
            model.addAttribute("closedNote", bookingService.closedNote(id, date));
            if (!bookingService.isHallAvailable(id, date)) {
                // Suggest up to 3 other halls that are free that day
                model.addAttribute("alternatives", bookingService.freeHallsOn(date, id, 1));
            }
        }
        return "hall-details";
    }
}