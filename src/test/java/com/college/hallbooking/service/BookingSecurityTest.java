package com.college.hallbooking.service;

import com.college.hallbooking.model.Booking;
import com.college.hallbooking.model.Hall;
import com.college.hallbooking.model.Review;
import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Tests the booking and review rules that stop cheating, without a database
class BookingSecurityTest {

    private BookingRepository bookings;
    private ReviewRepository reviews;
    private BookingService service;
    private ReviewService reviewService;
    private Hall hall;
    private User user;

    @BeforeEach
    void setUp() {
        bookings = mock(BookingRepository.class);
        reviews = mock(ReviewRepository.class);
        HallRepository halls = mock(HallRepository.class);
        UserRepository users = mock(UserRepository.class);
        SpecialDateRepository specialDates = mock(SpecialDateRepository.class);
        when(specialDates.findBySpecialDate(any())).thenReturn(List.of());
        when(users.findByRole("ADMIN")).thenReturn(List.of());
        when(bookings.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));
        service = new BookingService(bookings, mock(NotificationService.class), mock(WaitlistRepository.class),
                users, specialDates, mock(CouponRepository.class), halls);
        reviewService = new ReviewService(reviews, bookings, users);

        hall = new Hall();
        hall.setId(1L);
        hall.setName("Royal Palace Hall");
        hall.setCapacity(500);
        hall.setPricePerDay(new BigDecimal("75000"));
        when(halls.lockById(1L)).thenReturn(Optional.of(hall));
        user = new User();
        user.setId(7L);
        user.setName("Test User");
        when(users.lockById(7L)).thenReturn(Optional.of(user));
    }

    private Booking request(String eventType, LocalDate date) {
        Booking b = new Booking();
        b.setEventType(eventType);
        b.setEventDate(date);
        b.setGuests(50);
        return b;
    }

    private Booking saved(String status, String payment, int daysAhead) {
        Booking b = request("Wedding", LocalDate.now().plusDays(daysAhead));
        b.setId(1L);
        b.setUser(user);
        b.setHall(hall);
        b.setStatus(status);
        b.setPaymentStatus(payment);
        b.setTotalAmount(new BigDecimal("100000.00"));
        when(bookings.lockById(1L)).thenReturn(Optional.of(b));
        return b;
    }

    // ---------- Price and limits ----------
    @Test
    void eventTypeMustBeFromTheList() {
        LocalDate day = LocalDate.now().plusDays(30);
        assertThrows(IllegalArgumentException.class, () -> service.createBooking(user, hall, request("wedding", day)));
        assertThrows(IllegalArgumentException.class, () -> service.createBooking(user, hall, request("Marriage", day)));
        assertThrows(IllegalArgumentException.class, () -> service.createBooking(user, hall, request("", day)));
        assertThrows(IllegalArgumentException.class, () -> service.createBooking(user, hall, request(null, day)));
        assertEquals("PENDING", service.createBooking(user, hall, request("Wedding", day)).getStatus());
    }

    @Test
    void cannotBookManyYearsAhead() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createBooking(user, hall, request("Wedding", LocalDate.now().plusYears(20))));
    }

    @Test
    void onlyFiveRequestsCanWaitAtTheSameTime() {
        when(bookings.countByUserIdAndStatus(7L, "PENDING")).thenReturn(5L);
        assertThrows(IllegalStateException.class,
                () -> service.createBooking(user, hall, request("Wedding", LocalDate.now().plusDays(30))));
        verify(bookings, never()).save(any(Booking.class));
    }

    // ---------- Refunds ----------
    @Test
    void movingTheDateDoesNotGiveABiggerRefund() {
        Booking b = saved("APPROVED", "PAID", 10);              // today: 50%
        service.reschedule(1L, 7L, LocalDate.now().plusDays(90));
        assertEquals("PENDING", b.getStatus());
        assertEquals(50, service.refundFor(b).percent());       // still waiting for the new approval
        b.setStatus("APPROVED");
        assertEquals(50, service.refundFor(b).percent());       // approved again, 90 days before
        b.setEventDate(LocalDate.now().plusDays(3));
        assertEquals(0, service.refundFor(b).percent());        // the normal policy still counts too
    }

    @Test
    void movingARequestThatWasNeverApprovedKeepsTheFullRefund() {
        Booking b = saved("PENDING", "PAID", 10);
        service.reschedule(1L, 7L, LocalDate.now().plusDays(90));
        assertEquals(100, service.refundFor(b).percent());
        b.setStatus("APPROVED");
        assertEquals(100, service.refundFor(b).percent());
    }

    // ---------- Status changes ----------
    @Test
    void onlyWaitingBookingsCanBeApproved() {
        for (String status : List.of("CANCELLED", "REJECTED", "APPROVED")) {
            Booking b = saved(status, "UNPAID", 30);
            assertThrows(IllegalStateException.class, () -> service.updateStatus(1L, "APPROVED"));
            assertThrows(IllegalStateException.class, () -> service.updateStatus(1L, "REJECTED"));
            assertEquals(status, b.getStatus());
        }
        Booking waiting = saved("PENDING", "UNPAID", 30);
        service.updateStatus(1L, "APPROVED");
        assertEquals("APPROVED", waiting.getStatus());
    }

    @Test
    void cannotCancelAfterArriving() {
        Booking b = saved("APPROVED", "PAY_AT_VENUE", 0);
        assertTrue(service.canCancel(b));
        b.setCheckedInAt(LocalDateTime.now());
        assertFalse(service.canCancel(b));
    }

    // ---------- Reviews ----------
    @Test
    void onlyRealCustomersCanReviewAndOnlyOnce() {
        assertThrows(IllegalStateException.class, () -> reviewService.add(user, 1L, 5, "Never been there"));

        when(bookings.existsByUserIdAndHallIdAndStatusAndEventDateLessThanEqual(eq(7L), eq(1L), eq("APPROVED"), any()))
                .thenReturn(true);
        reviewService.add(user, 1L, 5, " Very nice hall ");
        verify(reviews, times(1)).save(any(Review.class));

        when(reviews.existsByUserIdAndHallId(7L, 1L)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> reviewService.add(user, 1L, 1, "Again"));
        verify(reviews, times(1)).save(any(Review.class));
    }

    @Test
    void reviewsNeedStarsAndWords() {
        assertThrows(IllegalArgumentException.class, () -> reviewService.add(user, 1L, 0, "No stars"));
        assertThrows(IllegalArgumentException.class, () -> reviewService.add(user, 1L, 6, "Too many stars"));
        assertThrows(IllegalArgumentException.class, () -> reviewService.add(user, 1L, 5, "   "));
    }
}
