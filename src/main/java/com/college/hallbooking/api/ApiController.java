package com.college.hallbooking.api;

import com.college.hallbooking.model.Booking;
import com.college.hallbooking.model.Coupon;
import com.college.hallbooking.model.Hall;
import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.HallRepository;
import com.college.hallbooking.service.BookingService;
import com.college.hallbooking.service.LoginAttemptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// JSON API for the booking system. Documented at /swagger-ui.html
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Hall booking API", description = "Halls, availability, prices and your bookings")
public class ApiController {

    private final HallRepository hallRepository;
    private final BookingService bookingService;
    private final LoginAttemptService attempts;

    public ApiController(HallRepository hallRepository, BookingService bookingService, LoginAttemptService attempts) {
        this.hallRepository = hallRepository;
        this.bookingService = bookingService;
        this.attempts = attempts;
    }

    // ---------- What the API sends back ----------
    public record HallDto(Long id, String name, String location, int capacity, BigDecimal pricePerDay,
                          String description, String imageUrl) {
        static HallDto of(Hall h) {
            return new HallDto(h.getId(), h.getName(), h.getLocation(), h.getCapacity(), h.getPricePerDay(),
                    h.getDescription(), h.getImageUrl());
        }
    }

    public record Availability(Long hallId, LocalDate date, boolean available, String reason, int extraPercent) {}

    public record Line(String item, BigDecimal amount) {}

    public record Quote(Long hallId, LocalDate date, String eventType, int guests, List<Line> lines,
                        BigDecimal subtotal, BigDecimal discount, BigDecimal total, String couponMessage) {}

    public record BookingDto(Long id, String hall, LocalDate eventDate, String eventType, int guests,
                             BigDecimal total, String status, String paymentStatus, String addOns) {
        static BookingDto of(Booking b) {
            return new BookingDto(b.getId(), b.getHall().getName(), b.getEventDate(), b.getEventType(), b.getGuests(),
                    b.getTotalAmount(), b.getStatus(), b.getPaymentStatus(), b.getAddOns());
        }
    }

    public record ApiError(int status, String message) {}

    private static ResponseEntity<Object> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiError(status.value(), message));
    }

    // ---------- Halls ----------
    @Operation(summary = "List all halls")
    @GetMapping("/halls")
    public List<HallDto> halls() {
        return hallRepository.findAll().stream().map(HallDto::of).toList();
    }

    @Operation(summary = "Get one hall")
    @GetMapping("/halls/{id}")
    public ResponseEntity<Object> hall(@PathVariable("id") Long id) {
        return hallRepository.findById(id)
                .<ResponseEntity<Object>>map(h -> ResponseEntity.ok(HallDto.of(h)))
                .orElseGet(() -> error(HttpStatus.NOT_FOUND, "Hall not found"));
    }

    @Operation(summary = "Is the hall free on a date?", description = "Also tells the weekend or festival extra % for that day.")
    @GetMapping("/halls/{id}/availability")
    public ResponseEntity<Object> availability(@PathVariable("id") Long id,
                                               @Parameter(example = "2026-12-20")
                                               @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        if (hallRepository.findById(id).isEmpty()) {
            return error(HttpStatus.NOT_FOUND, "Hall not found");
        }
        if (date.isBefore(LocalDate.now())) {
            return ResponseEntity.ok(new Availability(id, date, false, "This date has already passed", 0));
        }
        String closed = bookingService.closedNote(id, date);
        boolean free = bookingService.isHallAvailable(id, date);
        String reason = free ? null : (closed != null ? "Closed: " + closed : "Already booked");
        return ResponseEntity.ok(new Availability(id, date, free, reason, bookingService.extraPercent(id, date)));
    }

    @Operation(summary = "Dates already taken for a hall (from today)")
    @GetMapping("/halls/{id}/booked-dates")
    public ResponseEntity<Object> bookedDates(@PathVariable("id") Long id) {
        if (hallRepository.findById(id).isEmpty()) {
            return error(HttpStatus.NOT_FOUND, "Hall not found");
        }
        return ResponseEntity.ok(bookingService.getBookedDates(id));
    }

    @Operation(summary = "Halls that are free on a date", description = "Cheapest first, up to 3, with room for the guests.")
    @GetMapping("/halls/free")
    public List<HallDto> freeHalls(@Parameter(example = "2026-12-20")
                                   @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                   @RequestParam(value = "guests", defaultValue = "1") int guests) {
        return bookingService.freeHallsOn(date, -1L, guests).stream().map(HallDto::of).toList();
    }

    // ---------- Price ----------
    @Operation(summary = "Price breakdown for a booking",
            description = "Same rules as the website: event type extra, weekend/festival extra, add-ons and coupon.")
    @GetMapping("/quote")
    public ResponseEntity<Object> quote(@RequestParam("hallId") Long hallId,
                                        @Parameter(example = "2026-12-20")
                                        @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                        @Parameter(example = "Wedding") @RequestParam(value = "eventType", defaultValue = "Other") String eventType,
                                        @RequestParam(value = "guests", defaultValue = "1") int guests,
                                        @Parameter(description = "For example: Decoration,Catering")
                                        @RequestParam(value = "addOns", required = false) List<String> addOns,
                                        @RequestParam(value = "coupon", required = false) String coupon,
                                        HttpServletRequest request) {
        Hall hall = hallRepository.findById(hallId).orElse(null);
        if (hall == null) {
            return error(HttpStatus.NOT_FOUND, "Hall not found");
        }
        if (guests < 1 || guests > hall.getCapacity()) {
            return error(HttpStatus.BAD_REQUEST, "Guests must be between 1 and " + hall.getCapacity());
        }
        try {
            bookingService.checkEventType(eventType);
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        List<Line> lines = new ArrayList<>();
        lines.add(new Line("Hall price (1 day)", hall.getPricePerDay()));
        BigDecimal withType = bookingService.calculateTotal(hall, eventType);
        if (withType.compareTo(hall.getPricePerDay()) > 0) {
            lines.add(new Line("Event type extra (" + eventType + ")", withType.subtract(hall.getPricePerDay()).setScale(2, RoundingMode.HALF_UP)));
        }
        int extra = bookingService.extraPercent(hallId, date);
        BigDecimal hallPrice = withType.multiply(BigDecimal.valueOf(100 + extra)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        if (extra > 0) {
            lines.add(new Line("Weekend or festival extra (" + extra + "%)", hallPrice.subtract(withType).setScale(2, RoundingMode.HALF_UP)));
        }
        List<String> chosen = bookingService.cleanAddOns(addOns);
        for (String name : chosen) {
            lines.add(new Line(name, bookingService.calculateAddOns(List.of(name), guests)));
        }
        BigDecimal subtotal = hallPrice.add(bookingService.calculateAddOns(chosen, guests));
        BigDecimal discount = BigDecimal.ZERO;
        String couponMessage = null;
        String device = request.getRemoteAddr();
        if (coupon != null && !coupon.isBlank()
                && attempts.minutesBlocked("coupon", device, LoginAttemptService.MAX_COUPON_TRIES) > 0) {
            couponMessage = "Too many wrong codes. Please try again later.";
        } else if (coupon != null && !coupon.isBlank()) {
            try {
                Coupon c = bookingService.checkCoupon(coupon);
                discount = subtotal.multiply(BigDecimal.valueOf(c.getPercentOff())).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
                couponMessage = c.getPercentOff() + "% off applied";
            } catch (IllegalArgumentException e) {
                // While somebody is still typing, the first letters are not counted (codes have 3 or more)
                if (e instanceof BookingService.UnknownCouponException && coupon.trim().length() >= 3) {
                    attempts.count("coupon", device);
                }
                couponMessage = e.getMessage();
            }
        }
        return ResponseEntity.ok(new Quote(hallId, date, eventType, guests, lines, subtotal, discount,
                subtotal.subtract(discount), couponMessage));
    }

    // ---------- Your bookings (needs login on the website) ----------
    @Operation(summary = "Your own bookings", description = "Log in on the website first; the same browser session is used.")
    @GetMapping("/my/bookings")
    public ResponseEntity<Object> myBookings(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return error(HttpStatus.UNAUTHORIZED, "Please log in on the website first");
        }
        return ResponseEntity.ok(bookingService.getBookingsForUser(user.getId()).stream().map(BookingDto::of).toList());
    }
}
