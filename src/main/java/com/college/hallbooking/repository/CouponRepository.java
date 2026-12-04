package com.college.hallbooking.repository;

import com.college.hallbooking.model.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

    Optional<Coupon> findByCodeIgnoreCase(String code);

    List<Coupon> findAllByOrderByIdDesc();

    // Reads the coupon and locks its row while a booking uses it.
    // Written as plain SQL so it works on both MySQL (laptop) and TiDB (online).
    @Query(value = "SELECT * FROM coupons WHERE UPPER(code) = UPPER(:code) FOR UPDATE", nativeQuery = true)
    Optional<Coupon> lockByCode(@Param("code") String code);
}