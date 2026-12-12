package com.college.hallbooking.repository;

import com.college.hallbooking.model.PhotoFile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhotoFileRepository extends JpaRepository<PhotoFile, String> {
}
