package com.college.hallbooking.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Work the server does on its own: 1 minute after it starts, and then every hour.
@Component
public class BookingJobs {

    private static final Logger log = LoggerFactory.getLogger(BookingJobs.class);
    private final BookingService bookingService;

    public BookingJobs(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // Reminders 7 days and 1 day before each approved event
    @Scheduled(initialDelay = 60_000, fixedDelay = 3_600_000)
    public void reminders() {
        int sent = bookingService.sendReminders();
        if (sent > 0) {
            log.info("Sent {} event reminder(s)", sent);
        }
    }

    // Cancel approved bookings that stayed unpaid too long
    @Scheduled(initialDelay = 90_000, fixedDelay = 3_600_000)
    public void autoCancel() {
        int cancelled = bookingService.cancelUnpaidBookings();
        if (cancelled > 0) {
            log.info("Auto-cancelled {} unpaid booking(s)", cancelled);
        }
    }
}
