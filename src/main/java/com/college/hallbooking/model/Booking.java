package com.college.hallbooking.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@DynamicUpdate   // save only the columns that changed, so two changes at the same moment do not undo each other
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "hall_id")
    private Hall hall;

    @NotNull(message = "Event date is required")
    @FutureOrPresent(message = "Event date cannot be in the past")
    private LocalDate eventDate;

    @NotBlank(message = "Event type is required")
    private String eventType;

    @Min(value = 1, message = "Guests must be at least 1")
    private int guests;

    @Column(precision = 12, scale = 2)
    private BigDecimal totalAmount;

    // Coupon used, and how much it took off
    private String couponCode;
    @Column(precision = 12, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    // Extras chosen by the customer, e.g. "Decoration, DJ & sound"
    private String addOns;

    // PENDING, APPROVED, REJECTED or CANCELLED
    private String status = "PENDING";

    // UNPAID, PAID, PAY_AT_VENUE or REFUNDED
    private String paymentStatus = "UNPAID";

    // UPI, CARD or CASH
    private String paymentMethod;

    private String transactionId;

    private LocalDateTime paidAt;

    // Secret code printed as a QR code on the receipt, used for check-in
    @Column(unique = true)
    private String ticketCode;

    // When the customer was checked in at the venue
    private LocalDateTime checkedInAt;

    // Money given back when the booking was cancelled or rejected
    @Column(precision = 12, scale = 2)
    private BigDecimal refundAmount;

    private LocalDateTime cancelledAt;

    // How many times the date was changed (free once)
    @Column(nullable = false, columnDefinition = "int default 0")
    private int rescheduleCount = 0;

    // The first date, kept when the booking is moved to a new date
    private LocalDate originalDate;

    // An approved booking that was moved: the refund % on the day it was moved.
    // Moving the date can never give a better refund than this. Empty = no limit.
    private Integer refundCap;

    // When the admin approved it (used to cancel bookings left unpaid too long)
    private LocalDateTime approvedAt;

    // Reminders already sent (so each is sent only once)
    @Column(nullable = false, columnDefinition = "bit default 0")
    private boolean reminder7Sent = false;
    @Column(nullable = false, columnDefinition = "bit default 0")
    private boolean reminder1Sent = false;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Hall getHall() { return hall; }
    public void setHall(Hall hall) { this.hall = hall; }

    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public int getGuests() { return guests; }
    public void setGuests(int guests) { this.guests = guests; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount == null ? null : totalAmount.setScale(2, RoundingMode.HALF_UP);
    }

    public String getCouponCode() { return couponCode; }
    public void setCouponCode(String couponCode) { this.couponCode = couponCode; }

    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount == null ? BigDecimal.ZERO : discountAmount.setScale(2, RoundingMode.HALF_UP);
    }

    public String getAddOns() { return addOns; }
    public void setAddOns(String addOns) { this.addOns = addOns; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getTicketCode() { return ticketCode; }
    public void setTicketCode(String ticketCode) { this.ticketCode = ticketCode; }

    public LocalDateTime getCheckedInAt() { return checkedInAt; }
    public void setCheckedInAt(LocalDateTime checkedInAt) { this.checkedInAt = checkedInAt; }

    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }

    public BigDecimal getRefundAmount() { return refundAmount; }
    public void setRefundAmount(BigDecimal refundAmount) { this.refundAmount = refundAmount; }

    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }

    public int getRescheduleCount() { return rescheduleCount; }
    public void setRescheduleCount(int rescheduleCount) { this.rescheduleCount = rescheduleCount; }

    public LocalDate getOriginalDate() { return originalDate; }
    public void setOriginalDate(LocalDate originalDate) { this.originalDate = originalDate; }

    public Integer getRefundCap() { return refundCap; }
    public void setRefundCap(Integer refundCap) { this.refundCap = refundCap; }

    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }

    public boolean isReminder7Sent() { return reminder7Sent; }
    public void setReminder7Sent(boolean reminder7Sent) { this.reminder7Sent = reminder7Sent; }

    public boolean isReminder1Sent() { return reminder1Sent; }
    public void setReminder1Sent(boolean reminder1Sent) { this.reminder1Sent = reminder1Sent; }
}
