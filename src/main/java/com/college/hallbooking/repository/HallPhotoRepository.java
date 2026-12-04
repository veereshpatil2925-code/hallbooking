package com.college.hallbooking.repository;

import com.college.hallbooking.model.HallPhoto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HallPhotoRepository extends JpaRepository<HallPhoto, Long> {

    // Normal photos (panorama = false) or 360 photos (panorama = true) of one hall
    List<HallPhoto> findByHallIdAndPanoramaOrderByIdAsc(Long hallId, boolean panorama);

    long countByHallIdAndPanorama(Long hallId, boolean panorama);
}
