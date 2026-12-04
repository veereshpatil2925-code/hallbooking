package com.college.hallbooking.repository;

import com.college.hallbooking.model.Hall;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface HallRepository extends JpaRepository<Hall, Long> {

    // Reads the hall and locks its row until the booking is saved.
    // Written as plain SQL so it works on both MySQL (laptop) and TiDB (online).
    @Query(value = "SELECT * FROM halls WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<Hall> lockById(@Param("id") Long id);
}