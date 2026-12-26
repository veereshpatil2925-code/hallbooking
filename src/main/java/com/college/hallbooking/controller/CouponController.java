package com.college.hallbooking.controller;

import com.college.hallbooking.model.Coupon;
import com.college.hallbooking.service.BookingService;
import com.college.hallbooking.service.LoginAttemptService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
public class CouponController {

    private final BookingService bookingService;
    private final LoginAttemptService attempts;

    public CouponController(BookingService bookingService, LoginAttemptService attempts) {
        this.bookingService = bookingService;
        this.attempts = attempts;
    }

    // Used by the booking page to show the discount before booking
    @GetMapping("/coupons/check")
    @ResponseBody
    public Map<String, Object> check(@RequestParam("code") String code, HttpServletRequest request) {
        String device = request.getRemoteAddr();
        if (attempts.minutesBlocked("coupon", device, LoginAttemptService.MAX_COUPON_TRIES) > 0) {
            return Map.of("valid", false, "percent", 0, "message", "Too many wrong codes. Please try again later.");
        }
        try {
            Coupon coupon = bookingService.checkCoupon(code);
            return Map.of("valid", true, "percent", coupon.getPercentOff(),
                    "message", coupon.getPercentOff() + "% off applied");
        } catch (IllegalArgumentException e) {
            if (e instanceof BookingService.UnknownCouponException) {
                attempts.count("coupon", device);
            }
            return Map.of("valid", false, "percent", 0, "message", e.getMessage());
        }
    }
}
