package com.college.hallbooking.controller;

import com.college.hallbooking.model.Coupon;
import com.college.hallbooking.model.Hall;
import com.college.hallbooking.model.SpecialDate;
import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.CouponRepository;
import com.college.hallbooking.repository.HallRepository;
import com.college.hallbooking.repository.SpecialDateRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/offers")
public class AdminOffersController {

    private final SpecialDateRepository specialDateRepository;
    private final CouponRepository couponRepository;
    private final HallRepository hallRepository;

    public AdminOffersController(SpecialDateRepository specialDateRepository,
                                 CouponRepository couponRepository, HallRepository hallRepository) {
        this.specialDateRepository = specialDateRepository;
        this.couponRepository = couponRepository;
        this.hallRepository = hallRepository;
    }

    private boolean isAdmin(HttpSession session) {
        User user = (User) session.getAttribute("user");
        return user != null && "ADMIN".equals(user.getRole());
    }

    @GetMapping
    public String page(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        List<Hall> halls = hallRepository.findAll();
        Map<Long, String> hallNames = new HashMap<>();
        halls.forEach(h -> hallNames.put(h.getId(), h.getName()));

        model.addAttribute("halls", halls);
        model.addAttribute("hallNames", hallNames);
        model.addAttribute("specialDates",
                specialDateRepository.findBySpecialDateGreaterThanEqualOrderBySpecialDateAsc(LocalDate.now()));
        model.addAttribute("coupons", couponRepository.findAllByOrderByIdDesc());
        model.addAttribute("today", LocalDate.now().toString());
        return "admin-offers";
    }

    // ---------- Closed days and festival prices ----------

    @PostMapping("/dates")
    public String addDate(@RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                          @RequestParam(value = "hallId", required = false) Long hallId,
                          @RequestParam("type") String type,
                          @RequestParam(value = "extraPercent", required = false) Integer extraPercent,
                          @RequestParam(value = "note", required = false) String note,
                          HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        if (date.isBefore(LocalDate.now())) {
            ra.addFlashAttribute("errorMessage", "Choose today or a later date");
            return "redirect:/admin/offers";
        }
        if (!"CLOSED".equals(type) && !"PEAK".equals(type)) {
            ra.addFlashAttribute("errorMessage", "Choose Closed or Festival price");
            return "redirect:/admin/offers";
        }
        if ("PEAK".equals(type) && (extraPercent == null || extraPercent < 1 || extraPercent > 200)) {
            ra.addFlashAttribute("errorMessage", "Festival extra must be between 1% and 200%");
            return "redirect:/admin/offers";
        }
        if (hallId != null && !hallRepository.existsById(hallId)) {
            ra.addFlashAttribute("errorMessage", "Hall not found");
            return "redirect:/admin/offers";
        }
        SpecialDate s = new SpecialDate();
        s.setSpecialDate(date);
        s.setHallId(hallId);
        s.setType(type);
        s.setExtraPercent("PEAK".equals(type) ? extraPercent : 0);
        s.setNote(note == null || note.isBlank() ? null : note.trim().substring(0, Math.min(note.trim().length(), 80)));
        specialDateRepository.save(s);
        ra.addFlashAttribute("successMessage", "CLOSED".equals(type)
                ? "Date closed. Bookings already made for this date are NOT cancelled automatically - check Manage Bookings."
                : "Festival price added");
        return "redirect:/admin/offers";
    }

    @PostMapping("/dates/{id}/delete")
    public String deleteDate(@PathVariable("id") Long id, HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        specialDateRepository.deleteById(id);
        ra.addFlashAttribute("successMessage", "Removed");
        return "redirect:/admin/offers";
    }

    // ---------- Coupon codes ----------

    @PostMapping("/coupons")
    public String addCoupon(@RequestParam("code") String code,
                            @RequestParam("percentOff") int percentOff,
                            @RequestParam(value = "maxUses", required = false) Integer maxUses,
                            @RequestParam(value = "validUntil", required = false)
                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate validUntil,
                            HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        String clean = code.trim().toUpperCase();
        if (!clean.matches("[A-Z0-9@#._-]{3,30}")) {
            ra.addFlashAttribute("errorMessage", "Code must be 3 to 30 characters: letters, numbers or @ # . _ - (no spaces)");
        } else if (percentOff < 1 || percentOff > 90) {
            ra.addFlashAttribute("errorMessage", "Discount must be between 1% and 90%");
        } else if (maxUses != null && maxUses < 1) {
            ra.addFlashAttribute("errorMessage", "Max uses must be at least 1");
        } else if (couponRepository.findByCodeIgnoreCase(clean).isPresent()) {
            ra.addFlashAttribute("errorMessage", "This code already exists");
        } else {
            Coupon c = new Coupon();
            c.setCode(clean);
            c.setPercentOff(percentOff);
            c.setMaxUses(maxUses);
            c.setValidUntil(validUntil);
            couponRepository.save(c);
            ra.addFlashAttribute("successMessage", "Coupon " + clean + " created");
        }
        return "redirect:/admin/offers";
    }

    // Edit page for one coupon
    @GetMapping("/coupons/{id}/edit")
    public String editCoupon(@PathVariable("id") Long id, HttpSession session, Model model, RedirectAttributes ra) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        Coupon coupon = couponRepository.findById(id).orElse(null);
        if (coupon == null) {
            ra.addFlashAttribute("errorMessage", "Coupon not found");
            return "redirect:/admin/offers";
        }
        model.addAttribute("coupon", coupon);
        return "admin-coupon-edit";
    }

    // Save changes to a coupon
    @PostMapping("/coupons/{id}/edit")
    public String updateCoupon(@PathVariable("id") Long id,
                               @RequestParam("code") String code,
                               @RequestParam("percentOff") int percentOff,
                               @RequestParam(value = "maxUses", required = false) Integer maxUses,
                               @RequestParam("usedCount") int usedCount,
                               @RequestParam(value = "validUntil", required = false)
                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate validUntil,
                               @RequestParam(value = "active", required = false) String active,
                               HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        Coupon coupon = couponRepository.findById(id).orElse(null);
        if (coupon == null) {
            ra.addFlashAttribute("errorMessage", "Coupon not found");
            return "redirect:/admin/offers";
        }
        String back = "redirect:/admin/offers/coupons/" + id + "/edit";
        String clean = code.trim().toUpperCase();
        if (!clean.matches("[A-Z0-9@#._-]{3,30}")) {
            ra.addFlashAttribute("errorMessage", "Code must be 3 to 30 characters: letters, numbers or @ # . _ - (no spaces)");
            return back;
        }
        if (percentOff < 1 || percentOff > 90) {
            ra.addFlashAttribute("errorMessage", "Discount must be between 1% and 90%");
            return back;
        }
        if (maxUses != null && maxUses < 1) {
            ra.addFlashAttribute("errorMessage", "Max uses must be at least 1, or leave it empty for no limit");
            return back;
        }
        if (usedCount < 0) {
            ra.addFlashAttribute("errorMessage", "Times used cannot be below 0");
            return back;
        }
        boolean nameTaken = couponRepository.findByCodeIgnoreCase(clean)
                .filter(other -> !other.getId().equals(id))
                .isPresent();
        if (nameTaken) {
            ra.addFlashAttribute("errorMessage", "Another coupon already uses the code " + clean);
            return back;
        }
        coupon.setCode(clean);
        coupon.setPercentOff(percentOff);
        coupon.setMaxUses(maxUses);
        coupon.setUsedCount(usedCount);
        coupon.setValidUntil(validUntil);
        coupon.setActive(active != null);
        couponRepository.save(coupon);
        ra.addFlashAttribute("successMessage", "Coupon " + clean + " saved");
        return "redirect:/admin/offers";
    }

    // Delete a coupon (old bookings keep the code name on their receipt)
    @PostMapping("/coupons/{id}/delete")
    public String deleteCoupon(@PathVariable("id") Long id, HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        couponRepository.deleteById(id);
        ra.addFlashAttribute("successMessage", "Coupon deleted");
        return "redirect:/admin/offers";
    }

    @PostMapping("/coupons/{id}/toggle")
    public String toggleCoupon(@PathVariable("id") Long id, HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        couponRepository.findById(id).ifPresent(c -> {
            c.setActive(!c.isActive());
            couponRepository.save(c);
            ra.addFlashAttribute("successMessage", c.getCode() + (c.isActive() ? " turned on" : " turned off"));
        });
        return "redirect:/admin/offers";
    }
}
