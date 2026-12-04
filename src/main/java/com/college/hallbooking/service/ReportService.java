package com.college.hallbooking.service;

import com.college.hallbooking.model.Booking;
import com.college.hallbooking.repository.BookingRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Numbers for the admin's monthly report (by event date)
@Service
public class ReportService {

    private final BookingRepository bookingRepository;

    public ReportService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    public record HallRow(String name, long bookings, BigDecimal value) {}

    public record MonthlyReport(
            YearMonth month,
            long bookings, long confirmed, long waiting, long cancelled,
            BigDecimal confirmedValue, BigDecimal collected, BigDecimal averageValue,
            List<HallRow> halls,
            Map<String, Long> addOns,
            Map<String, Long> eventTypes,
            List<Long> perWeekday,          // Monday .. Sunday
            List<Long> perMonthOfYear) {}   // January .. December of the same year

    private static boolean active(Booking b) {
        return "PENDING".equals(b.getStatus()) || "APPROVED".equals(b.getStatus());
    }

    private static BigDecimal amount(Booking b) {
        return b.getTotalAmount() == null ? BigDecimal.ZERO : b.getTotalAmount();
    }

    // Money we actually keep from this booking
    private static BigDecimal collected(Booking b) {
        String pay = b.getPaymentStatus();
        if ("PAID".equals(pay) && "APPROVED".equals(b.getStatus())) {
            return amount(b);
        }
        if ("PARTLY_REFUNDED".equals(pay) || "NO_REFUND".equals(pay)) {
            BigDecimal refund = b.getRefundAmount() == null ? BigDecimal.ZERO : b.getRefundAmount();
            return amount(b).subtract(refund);
        }
        return BigDecimal.ZERO;
    }

    public MonthlyReport build(YearMonth month) {
        List<Booking> all = bookingRepository.findAll();
        List<Booking> inMonth = all.stream()
                .filter(b -> b.getEventDate() != null && YearMonth.from(b.getEventDate()).equals(month))
                .toList();

        long confirmed = inMonth.stream().filter(b -> "APPROVED".equals(b.getStatus())).count();
        long waiting = inMonth.stream().filter(b -> "PENDING".equals(b.getStatus())).count();
        long cancelled = inMonth.stream().filter(b -> "CANCELLED".equals(b.getStatus()) || "REJECTED".equals(b.getStatus())).count();

        BigDecimal confirmedValue = inMonth.stream().filter(b -> "APPROVED".equals(b.getStatus()))
                .map(ReportService::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal collected = inMonth.stream().map(ReportService::collected).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Booking> live = inMonth.stream().filter(ReportService::active).toList();
        BigDecimal average = live.isEmpty() ? BigDecimal.ZERO
                : live.stream().map(ReportService::amount).reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(live.size()), 0, RoundingMode.HALF_UP);

        // Busiest halls (waiting + approved)
        Map<String, long[]> counts = new LinkedHashMap<>();
        Map<String, BigDecimal> values = new LinkedHashMap<>();
        for (Booking b : live) {
            String name = b.getHall().getName();
            counts.computeIfAbsent(name, k -> new long[1])[0]++;
            values.merge(name, amount(b), BigDecimal::add);
        }
        List<HallRow> halls = new ArrayList<>();
        counts.forEach((name, c) -> halls.add(new HallRow(name, c[0], values.get(name))));
        halls.sort((a, b) -> Long.compare(b.bookings(), a.bookings()));

        // Add-ons and event types
        Map<String, Long> addOns = new LinkedHashMap<>();
        for (BookingService.AddOn a : BookingService.ADD_ONS) {
            addOns.put(a.name(), live.stream().filter(b -> b.getAddOns() != null && b.getAddOns().contains(a.name())).count());
        }
        Map<String, Long> eventTypes = new LinkedHashMap<>();
        live.forEach(b -> eventTypes.merge(b.getEventType() == null ? "Other" : b.getEventType(), 1L, Long::sum));

        // Busiest days of the week
        List<Long> perWeekday = new ArrayList<>();
        for (DayOfWeek d : DayOfWeek.values()) {
            perWeekday.add(live.stream().filter(b -> b.getEventDate().getDayOfWeek() == d).count());
        }

        // Each month of the same year (waiting + approved)
        List<Long> perMonth = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            YearMonth ym = YearMonth.of(month.getYear(), m);
            perMonth.add(all.stream().filter(ReportService::active)
                    .filter(b -> b.getEventDate() != null && YearMonth.from(b.getEventDate()).equals(ym)).count());
        }

        return new MonthlyReport(month, inMonth.size(), confirmed, waiting, cancelled,
                confirmedValue, collected, average, halls, addOns, eventTypes, perWeekday, perMonth);
    }
}
