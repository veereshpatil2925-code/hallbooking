package com.college.hallbooking.controller;

import com.college.hallbooking.model.Booking;
import com.college.hallbooking.model.Hall;
import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.HallRepository;
import com.college.hallbooking.service.BookingService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final HallRepository hallRepository;
    private final BookingService bookingService;

    public AdminController(HallRepository hallRepository, BookingService bookingService) {
        this.hallRepository = hallRepository;
        this.bookingService = bookingService;
    }

    private boolean isAdmin(HttpSession session) {
        User user = (User) session.getAttribute("user");
        return user != null && "ADMIN".equals(user.getRole());
    }

    @GetMapping
    public String dashboard(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        List<Booking> all = bookingService.getAllBookings();
        model.addAttribute("hallCount", hallRepository.count());
        model.addAttribute("totalBookings", all.size());
        model.addAttribute("pendingBookings",
                all.stream().filter(b -> "PENDING".equals(b.getStatus())).count());
        model.addAttribute("approvedBookings",
                all.stream().filter(b -> "APPROVED".equals(b.getStatus())).count());

        // ---------- Chart data ----------
        List<Booking> active = all.stream()
                .filter(b -> "PENDING".equals(b.getStatus()) || "APPROVED".equals(b.getStatus()))
                .toList();
        List<Booking> paid = all.stream()
                .filter(b -> "PAID".equals(b.getPaymentStatus()))
                .toList();

        // 12 months: the last 5, this month, and the next 6 (by event date)
        DateTimeFormatter label = DateTimeFormatter.ofPattern("MMM yy");
        YearMonth first = YearMonth.now().minusMonths(5);
        List<String> months = new ArrayList<>();
        List<Long> bookingsPerMonth = new ArrayList<>();
        List<Long> revenuePerMonth = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            YearMonth month = first.plusMonths(i);
            months.add(month.format(label));
            bookingsPerMonth.add(active.stream()
                    .filter(b -> YearMonth.from(b.getEventDate()).equals(month))
                    .count());
            revenuePerMonth.add(paid.stream()
                    .filter(b -> YearMonth.from(b.getEventDate()).equals(month))
                    .map(Booking::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValue());
        }

        // Most booked halls (top 6)
        Map<String, Long> perHall = active.stream()
                .collect(Collectors.groupingBy(b -> b.getHall().getName(), Collectors.counting()));
        List<Map.Entry<String, Long>> topHalls = perHall.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(6)
                .toList();

        model.addAttribute("months", months);
        model.addAttribute("bookingsPerMonth", bookingsPerMonth);
        model.addAttribute("revenuePerMonth", revenuePerMonth);
        model.addAttribute("hallNames", topHalls.stream().map(Map.Entry::getKey).toList());
        model.addAttribute("hallCounts", topHalls.stream().map(Map.Entry::getValue).toList());
        model.addAttribute("totalRevenue",
                paid.stream().map(Booking::getTotalAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .setScale(0, RoundingMode.HALF_UP).longValue());
        return "admin-dashboard";
    }

    // ---------- Halls ----------

    @GetMapping("/halls")
    public String halls(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        model.addAttribute("halls", hallRepository.findAll());
        return "admin-halls";
    }

    @GetMapping("/halls/new")
    public String newHall(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        model.addAttribute("hall", new Hall());
        return "hall-form";
    }

    @GetMapping("/halls/{id}/edit")
    public String editHall(@PathVariable("id") Long id, HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        Hall hall = hallRepository.findById(id).orElse(null);
        if (hall == null) {
            return "redirect:/admin/halls";
        }
        model.addAttribute("hall", hall);
        return "hall-form";
    }

    @PostMapping("/halls/save")
    public String saveHall(@Valid @ModelAttribute("hall") Hall hall,
                           BindingResult result,
                           HttpSession session,
                           RedirectAttributes ra) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        if (result.hasErrors()) {
            return "hall-form";
        }
        hallRepository.save(hall);
        ra.addFlashAttribute("successMessage", "Hall saved");
        return "redirect:/admin/halls";
    }

    @PostMapping("/halls/{id}/delete")
    public String deleteHall(@PathVariable("id") Long id, HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        try {
            hallRepository.deleteById(id);
            ra.addFlashAttribute("successMessage", "Hall deleted");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("errorMessage", "This hall has bookings, so it cannot be deleted");
        }
        return "redirect:/admin/halls";
    }

    // ---------- Bookings ----------

    // Download bookings as a file that opens in Excel
    @GetMapping("/bookings/export")
    public ResponseEntity<byte[]> exportBookings(@RequestParam(value = "status", required = false) String status,
                                                 HttpSession session) {
        if (!isAdmin(session)) {
            return ResponseEntity.status(HttpStatus.FOUND).location(URI.create("/login")).build();
        }
        String filter = status == null ? "ALL" : status.toUpperCase();
        List<Booking> rows = bookingService.getAllBookings().stream()
                .filter(b -> "ALL".equals(filter) || filter.equals(b.getStatus()))
                .toList();

        StringBuilder csv = new StringBuilder("\uFEFF"); // lets Excel read the file as UTF-8
        csv.append("Booking ID,Customer,Email,Phone,Hall,Event date,Event type,Guests,Add-ons,")
           .append("Amount,Status,Payment,Method,Transaction,Paid at,Checked in\r\n");
        for (Booking b : rows) {
            csv.append(String.join(",",
                    cell(b.getId()),
                    cell(b.getUser().getName()),
                    cell(b.getUser().getEmail()),
                    cell(b.getUser().getPhone()),
                    cell(b.getHall().getName()),
                    cell(b.getEventDate()),
                    cell(b.getEventType()),
                    cell(b.getGuests()),
                    cell(b.getAddOns()),
                    cell(b.getTotalAmount() == null ? null : b.getTotalAmount().setScale(0, RoundingMode.HALF_UP)),
                    cell(b.getStatus()),
                    cell(b.getPaymentStatus()),
                    cell(b.getPaymentMethod()),
                    cell(b.getTransactionId()),
                    cell(b.getPaidAt()),
                    cell(b.getCheckedInAt())))
               .append("\r\n");
        }

        String fileName = "bookings-" + filter.toLowerCase() + "-" + LocalDate.now() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    // One safe spreadsheet cell
    private static String cell(Object value) {
        String text = value == null ? "" : value.toString();
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text; // stops Excel treating it as a formula
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    @GetMapping("/bookings")
    public String bookings(@RequestParam(value = "status", required = false) String status,
                           @RequestParam(value = "page", defaultValue = "1") int page,
                           HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        List<Booking> all = bookingService.getAllBookings();
        String filter = status == null ? "ALL" : status.toUpperCase();
        List<Booking> shown = "ALL".equals(filter)
                ? all
                : all.stream().filter(b -> filter.equals(b.getStatus())).toList();

        // 20 bookings per page
        int pageSize = 20;
        int totalPages = Math.max(1, (shown.size() + pageSize - 1) / pageSize);
        int current = Math.min(Math.max(page, 1), totalPages);
        int from = (current - 1) * pageSize;
        int to = Math.min(from + pageSize, shown.size());

        model.addAttribute("bookings", shown.subList(from, to));
        model.addAttribute("page", current);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("shownCount", shown.size());
        model.addAttribute("filter", filter);
        model.addAttribute("countAll", all.size());
        model.addAttribute("countPending", all.stream().filter(b -> "PENDING".equals(b.getStatus())).count());
        model.addAttribute("countApproved", all.stream().filter(b -> "APPROVED".equals(b.getStatus())).count());
        model.addAttribute("countRejected", all.stream().filter(b -> "REJECTED".equals(b.getStatus())).count());
        model.addAttribute("countCancelled", all.stream().filter(b -> "CANCELLED".equals(b.getStatus())).count());
        return "admin-bookings";
    }

    @PostMapping("/bookings/{id}/status")
    public String updateStatus(@PathVariable("id") Long id,
                               @RequestParam("status") String status,
                               HttpSession session,
                               RedirectAttributes ra) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        try {
            bookingService.updateStatus(id, status);
            ra.addFlashAttribute("successMessage", "Booking " + status.toLowerCase());
        } catch (IllegalArgumentException | IllegalStateException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/bookings";
    }
}