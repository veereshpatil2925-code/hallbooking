package com.college.hallbooking.repository;

import com.college.hallbooking.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    // Scheduled jobs: approved but unpaid bookings approved before a time.
    // The rows are locked, so a customer who pays at this very moment is not cancelled by mistake.
    @Query(value = "SELECT * FROM bookings WHERE status = :status AND payment_status = :paymentStatus"
            + " AND approved_at < :before FOR UPDATE", nativeQuery = true)
    List<Booking> findByStatusAndPaymentStatusAndApprovedAtBefore(@Param("status") String status,
                                                                  @Param("paymentStatus") String paymentStatus,
                                                                  @Param("before") LocalDateTime before);

    // Reads one booking and locks its row until the change is saved, so paying, cancelling, moving
    // and approving the same booking happen one after the other.
    // Written as plain SQL so it works on both MySQL (laptop) and TiDB (online).
    @Query(value = "SELECT * FROM bookings WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<Booking> lockById(@Param("id") Long id);

    // How many requests of this customer are still waiting for the admin?
    long countByUserIdAndStatus(Long userId, String status);

    // Reviews: did this customer have an approved event in this hall, today or earlier?
    boolean existsByUserIdAndHallIdAndStatusAndEventDateLessThanEqual(Long userId, Long hallId, String status, LocalDate day);
}
