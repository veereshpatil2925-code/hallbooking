package com.college.hallbooking.service;

import com.college.hallbooking.model.Booking;
import com.college.hallbooking.model.Hall;
import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Tests the refund, change-date, reminder, auto-cancel and report rules without a database
class NewFeaturesTest {

    private BookingRepository bookingRepository;
    private HallRepository hallRepository;
    private NotificationService notificationService;
    private BookingService service;
    private Hall hall;
    private User user;

    @BeforeEach
    void setUp() {
        bookingRepository = mock(BookingRepository.class);
        hallRepository = mock(HallRepository.class);
        notificationService = mock(NotificationService.class);
        SpecialDateRepository specialDates = mock(SpecialDateRepository.class);
        when(specialDates.findBySpecialDate(any())).thenReturn(List.of());
        UserRepository users = mock(UserRepository.class);
        when(users.findByRole("ADMIN")).thenReturn(List.of());
        service = new BookingService(bookingRepository, notificationService, mock(WaitlistRepository.class),
                users, specialDates, mock(CouponRepository.class), hallRepository);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        hall = new Hall();
        hall.setId(1L);
        hall.setName("Royal Palace Hall");
        hall.setCapacity(500);
        hall.setPricePerDay(new BigDecimal("75000"));
        user = new User();
        user.setId(7L);
        user.setName("Test User");
    }

    private Booking booking(String status, String payment, int daysAhead) {
        Booking b = new Booking();
        b.setId(1L);
        b.setUser(user);
        b.setHall(hall);
        b.setEventType("Wedding");
        b.setStatus(status);
        b.setPaymentStatus(payment);
        b.setTotalAmount(new BigDecimal("100000.00"));
        b.setEventDate(LocalDate.now().plusDays(daysAhead));
        return b;
    }

    // ---------- Refunds ----------
    @Test
    void unpaidBookingHasNothingToRefund() {
        assertEquals(0, service.refundFor(booking("APPROVED", "UNPAID", 40)).percent());
    }

    @Test
    void paidButNotApprovedGetsFullRefund() {
        assertEquals(100, service.refundFor(booking("PENDING", "PAID", 2)).percent());
    }

    @Test
    void thirtyOrMoreDaysBeforeGivesFullRefund() {
        BookingService.RefundInfo r = service.refundFor(booking("APPROVED", "PAID", 40));
        assertEquals(100, r.percent());
        assertEquals(0, new BigDecimal("100000").compareTo(r.amount()));
    }

    @Test
    void tenDaysBeforeGivesHalfRefund() {
        BookingService.RefundInfo r = service.refundFor(booking("APPROVED", "PAID", 10));
        assertEquals(50, r.percent());
        assertEquals(0, new BigDecimal("50000").compareTo(r.amount()));
    }

    @Test
    void lastWeekGivesNoRefund() {
        assertEquals(0, service.refundFor(booking("APPROVED", "PAID", 3)).percent());
    }

    @Test
    void cancellingMarksPartRefund() {
        Booking b = booking("APPROVED", "PAID", 10);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(b));
        service.cancelBooking(1L, 7L);
        assertEquals("CANCELLED", b.getStatus());
        assertEquals("PARTLY_REFUNDED", b.getPaymentStatus());
        assertEquals(0, new BigDecimal("50000").compareTo(b.getRefundAmount()));
    }

    @Test
    void someoneElseCannotCancel() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking("PENDING", "UNPAID", 20)));
        assertThrows(IllegalStateException.class, () -> service.cancelBooking(1L, 99L));
    }

    @Test
    void pastEventCannotBeCancelled() {
        assertFalse(service.canCancel(booking("APPROVED", "PAID", -1)));
    }

    // ---------- Change date ----------
    @Test
    void canMoveWhenFarEnoughAway() {
        assertNull(service.rescheduleBlock(booking("APPROVED", "PAID", 20)));
    }

    @Test
    void cannotMoveInTheLastWeek() {
        assertNotNull(service.rescheduleBlock(booking("APPROVED", "PAID", 3)));
    }

    @Test
    void cannotMoveTwice() {
        Booking b = booking("PENDING", "UNPAID", 20);
        b.setRescheduleCount(1);
        assertNotNull(service.rescheduleBlock(b));
    }

    @Test
    void cannotMoveToABookedDay() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking("APPROVED", "PAID", 20)));
        when(hallRepository.lockById(1L)).thenReturn(Optional.of(hall));
        when(bookingRepository.existsByHallIdAndEventDateAndStatusIn(eq(1L), any(), anyList())).thenReturn(true);
        assertThrows(IllegalStateException.class,
                () -> service.reschedule(1L, 7L, LocalDate.now().plusDays(30)));
    }

    @Test
    void movingKeepsTheOldDateAndNeedsApprovalAgain() {
        Booking b = booking("APPROVED", "PAID", 20);
        LocalDate oldDate = b.getEventDate();
        LocalDate newDate = LocalDate.now().plusDays(30);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(b));
        when(hallRepository.lockById(1L)).thenReturn(Optional.of(hall));
        when(bookingRepository.existsByHallIdAndEventDateAndStatusIn(eq(1L), any(), anyList())).thenReturn(false);

        service.reschedule(1L, 7L, newDate);

        assertEquals(newDate, b.getEventDate());
        assertEquals(oldDate, b.getOriginalDate());
        assertEquals(1, b.getRescheduleCount());
        assertEquals("PENDING", b.getStatus());
        assertEquals(0, new BigDecimal("100000").compareTo(b.getTotalAmount()));   // price unchanged
    }

    // ---------- Scheduled jobs ----------
    @Test
    void reminderIsSentOnlyOnce() {
        Booking b = booking("APPROVED", "PAID", 5);
        when(bookingRepository.findByStatusAndEventDateBetween(eq("APPROVED"), any(), any())).thenReturn(List.of(b));
        assertEquals(1, service.sendReminders());
        assertTrue(b.isReminder7Sent());
        assertEquals(0, service.sendReminders());      // second run: nothing new
    }

    @Test
    void dayBeforeReminderIsSent() {
        Booking b = booking("APPROVED", "PAID", 1);
        when(bookingRepository.findByStatusAndEventDateBetween(eq("APPROVED"), any(), any())).thenReturn(List.of(b));
        assertEquals(1, service.sendReminders());
        assertTrue(b.isReminder1Sent());
    }

    @Test
    void unpaidApprovedBookingsAreCancelled() {
        Booking b = booking("APPROVED", "UNPAID", 20);
        b.setApprovedAt(LocalDateTime.now().minusDays(5));
        when(bookingRepository.findByStatusAndPaymentStatusAndApprovedAtBefore(eq("APPROVED"), eq("UNPAID"), any()))
                .thenReturn(List.of(b));
        assertEquals(1, service.cancelUnpaidBookings());
        assertEquals("CANCELLED", b.getStatus());
        verify(notificationService, atLeastOnce()).send(eq(7L), anyString(), anyString());
    }

    // ---------- Monthly report ----------
    @Test
    void reportCountsAndCollectedMoney() {
        YearMonth month = YearMonth.now().plusMonths(2);
        Booking paid = booking("APPROVED", "PAID", 0);
        paid.setEventDate(month.atDay(10));
        Booking partly = booking("CANCELLED", "PARTLY_REFUNDED", 0);
        partly.setEventDate(month.atDay(12));
        partly.setRefundAmount(new BigDecimal("50000"));
        Booking waiting = booking("PENDING", "UNPAID", 0);
        waiting.setEventDate(month.atDay(14));
        when(bookingRepository.findAll()).thenReturn(List.of(paid, partly, waiting));

        ReportService.MonthlyReport r = new ReportService(bookingRepository).build(month);

        assertEquals(3, r.bookings());
        assertEquals(1, r.confirmed());
        assertEquals(1, r.waiting());
        assertEquals(1, r.cancelled());
        // 100,000 paid + 50,000 kept from the part-refunded cancellation
        assertEquals(0, new BigDecimal("150000").compareTo(r.collected()));
    }
}
