package com.bookstore.repository;

import com.bookstore.entity.Coupon;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CouponRepository extends JpaRepository<Coupon, Long> {

    @Query("SELECT c FROM Coupon c WHERE " +
           "LOWER(c.code) LIKE LOWER(CONCAT('%', :keyword, '%')) AND " +
           "(:status = '' OR " +
           "   (:status = 'ACTIVE' AND c.isActive = true AND c.endDate >= CURRENT_TIMESTAMP) OR " +
           "   (:status = 'INACTIVE' AND c.isActive = false) OR " +
           "   (:status = 'EXPIRED' AND c.isActive = true AND c.endDate < CURRENT_TIMESTAMP) " +
           ")")
    Page<Coupon> findByFilters(@Param("keyword") String keyword, @Param("status") String status, Pageable pageable);

    List<Coupon> findByIsActiveTrue();
    
    Optional<Coupon> findByCode(String code);
}

