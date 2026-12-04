package com.college.hallbooking.repository;

import com.college.hallbooking.model.SpecialDate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface SpecialDateRepository extends JpaRepository<SpecialDate, Long> {

    List<SpecialDate> findBySpecialDate(LocalDate specialDate);

    // Today and later, earliest first
    List<SpecialDate> findBySpecialDateGreaterThanEqualOrderBySpecialDateAsc(LocalDate from);
}
