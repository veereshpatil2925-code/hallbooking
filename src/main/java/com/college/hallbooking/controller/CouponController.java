package com.college.hallbooking.controller;

import com.college.hallbooking.model.Coupon;
import com.college.hallbooking.service.BookingService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
public class CouponController {

    private final BookingService bookingService;

    public CouponController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // Used by the booking page to show the discount before booking
    @GetMapping("/coupons/check")
    @ResponseBody
    public Map<String, Object> check(@RequestParam("code") String code) {
        try {
            Coupon coupon = bookingService.checkCoupon(code);
            return Map.of("valid", true, "percent", coupon.getPercentOff(),
                    "message", coupon.getPercentOff() + "% off applied");
        } catch (IllegalArgumentException e) {
            return Map.of("valid", false, "percent", 0, "message", e.getMessage());
        }
    }
}
