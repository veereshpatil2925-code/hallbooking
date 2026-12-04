package com.college.hallbooking.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "special_dates")
public class SpecialDate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Empty means the rule is for ALL halls
    private Long hallId;

    private LocalDate specialDate;

    // CLOSED (no bookings) or PEAK (higher price, e.g. festival)
    private String type;

    // Extra price for PEAK days, e.g. 25 = 25% more
    private int extraPercent;

    // Reason shown to customers, e.g. "Diwali" or "Repairs"
    private String note;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getHallId() { return hallId; }
    public void setHallId(Long hallId) { this.hallId = hallId; }

    public LocalDate getSpecialDate() { return specialDate; }
    public void setSpecialDate(LocalDate specialDate) { this.specialDate = specialDate; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public int getExtraPercent() { return extraPercent; }
    public void setExtraPercent(int extraPercent) { this.extraPercent = extraPercent; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
