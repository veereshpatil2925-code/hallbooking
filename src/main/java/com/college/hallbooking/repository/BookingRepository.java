package com.college.hallbooking.repository;

import com.college.hallbooking.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    // Double-booking check: is this hall already taken on this date?
    boolean existsByHallIdAndEventDateAndStatusIn(Long hallId, LocalDate eventDate, List<String> statuses);

    // Calendar: active bookings of one hall from a date onwards
    List<Booking> findByHallIdAndStatusInAndEventDateGreaterThanEqual(Long hallId, List<String> statuses, LocalDate from);

    // QR check-in: find a booking by the code on its receipt
    Optional<Booking> findByTicketCode(String ticketCode);

    // A user's own bookings, newest event first
    List<Booking> findByUserIdOrderByEventDateDesc(Long userId);

    // All bookings for the admin panel, newest event first
    List<Booking> findAllByOrderByEventDateDesc();

    // Scheduled jobs: approved bookings with events in a date range (for reminders)
    List<Booking> findByStatusAndEventDateBetween(String status, LocalDate from, LocalDate to);

    // Scheduled jobs: approved but unpaid bookings approved before a time
    List<Booking> findByStatusAndPaymentStatusAndApprovedAtBefore(String status, String paymentStatus, LocalDateTime before);
}
