package com.college.hallbooking.service;

import com.college.hallbooking.model.Coupon;
import com.college.hallbooking.model.Hall;
import com.college.hallbooking.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// Tests the price, add-on, weekend and coupon rules without a database
class BookingServiceTest {

    private CouponRepository couponRepository;
    private BookingService service;
    private Hall hall;

    @BeforeEach
    void setUp() {
        couponRepository = mock(CouponRepository.class);
        SpecialDateRepository specialDateRepository = mock(SpecialDateRepository.class);
        when(specialDateRepository.findBySpecialDate(any())).thenReturn(List.of());
        service = new BookingService(mock(BookingRepository.class), mock(NotificationService.class),
                mock(WaitlistRepository.class), mock(UserRepository.class), specialDateRepository,
                couponRepository, mock(HallRepository.class));
        hall = new Hall();
        hall.setId(1L);
        hall.setPricePerDay(new BigDecimal("75000"));
    }

    @Test
    void weddingCostsTwentyPercentMore() {
        assertEquals(0, new BigDecimal("90000").compareTo(service.calculateTotal(hall, "Wedding")));
    }

    @Test
    void corporateCostsTenPercentMore() {
        assertEquals(0, new BigDecimal("82500").compareTo(service.calculateTotal(hall, "Corporate")));
    }

    @Test
    void birthdayHasNoExtra() {
        assertEquals(0, new BigDecimal("75000").compareTo(service.calculateTotal(hall, "Birthday")));
    }

    @Test
    void cateringIsChargedPerGuest() {
        // Decoration 15,000 + Catering 350 x 100 guests = 50,000
        BigDecimal addOns = service.calculateAddOns(List.of("Decoration", "Catering"), 100);
        assertEquals(0, new BigDecimal("50000").compareTo(addOns));
    }

    @Test
    void unknownAddOnsAreIgnored() {
        assertEquals(List.of("DJ & sound"), service.cleanAddOns(List.of("Free car", "DJ & sound")));
    }

    @Test
    void saturdayCostsWeekendExtra() {
        LocalDate saturday = LocalDate.of(2026, 12, 5);
        assertEquals(BookingService.WEEKEND_EXTRA_PERCENT, service.extraPercent(1L, saturday));
    }

    @Test
    void mondayHasNoExtra() {
        LocalDate monday = LocalDate.of(2026, 12, 7);
        assertEquals(0, service.extraPercent(1L, monday));
    }

    @Test
    void turnedOffCouponIsRejected() {
        Coupon coupon = new Coupon();
        coupon.setCode("OFF10");
        coupon.setPercentOff(10);
        coupon.setActive(false);
        when(couponRepository.findByCodeIgnoreCase("OFF10")).thenReturn(Optional.of(coupon));
        assertThrows(IllegalArgumentException.class, () -> service.checkCoupon("OFF10"));
    }

    @Test
    void usedUpCouponIsRejected() {
        Coupon coupon = new Coupon();
        coupon.setCode("ONCE");
        coupon.setPercentOff(10);
        coupon.setMaxUses(1);
        coupon.setUsedCount(1);
        when(couponRepository.findByCodeIgnoreCase("ONCE")).thenReturn(Optional.of(coupon));
        assertThrows(IllegalArgumentException.class, () -> service.checkCoupon("ONCE"));
    }

    @Test
    void validCouponIsAccepted() {
        Coupon coupon = new Coupon();
        coupon.setCode("FESTIVE20");
        coupon.setPercentOff(20);
        when(couponRepository.findByCodeIgnoreCase("FESTIVE20")).thenReturn(Optional.of(coupon));
        assertEquals(20, service.checkCoupon("FESTIVE20").getPercentOff());
    }

    @Test
    void unknownCouponIsRejected() {
        when(couponRepository.findByCodeIgnoreCase("NOPE")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.checkCoupon("NOPE"));
    }
}
