package com.bookstore.repository;

import com.bookstore.entity.FlashSale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Repository
public interface FlashSaleRepository extends JpaRepository<FlashSale, Long> {
    
    Page<FlashSale> findByTitleContainingIgnoreCase(String keyword, Pageable pageable);

    @Query("SELECT fs FROM FlashSale fs WHERE fs.isActive = true AND fs.startTime <= :now AND fs.endTime > :now ORDER BY fs.endTime ASC")
    List<FlashSale> findActiveFlashSales(@Param("now") LocalDateTime now);

    @Query("SELECT fs FROM FlashSale fs LEFT JOIN FETCH fs.items i LEFT JOIN FETCH i.book WHERE fs.isActive = true AND fs.startTime <= :now AND fs.endTime > :now ORDER BY fs.endTime ASC")
    List<FlashSale> findActiveFlashSalesWithItems(@Param("now") LocalDateTime now);
}
