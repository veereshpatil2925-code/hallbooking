package com.college.hallbooking.repository;

import com.college.hallbooking.model.Hall;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface HallRepository extends JpaRepository<Hall, Long> {

    // Reads the hall and locks its row until the booking is saved
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Hall h where h.id = :id")
    Optional<Hall> lockById(@Param("id") Long id);
}