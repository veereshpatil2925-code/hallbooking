package com.college.hallbooking.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "hall_photos")
public class HallPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long hallId;

    // File name inside the uploads/halls folder
    private String fileName;

    // true = 360 degree photo, false = normal photo
    private boolean panorama;

    private LocalDateTime createdAt = LocalDateTime.now();

    // Web address of the picture
    @Transient
    public String getUrl() { return "/uploads/halls/" + fileName; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getHallId() { return hallId; }
    public void setHallId(Long hallId) { this.hallId = hallId; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public boolean isPanorama() { return panorama; }
    public void setPanorama(boolean panorama) { this.panorama = panorama; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
