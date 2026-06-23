package com.bookstore.repository;

import com.bookstore.entity.StockLot;
import com.bookstore.entity.StockLotStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockLotRepository extends JpaRepository<StockLot, Long> {

    @Query("SELECT DISTINCT s FROM StockLot s LEFT JOIN s.items i LEFT JOIN i.book b " +
           "WHERE (:keyword IS NULL OR :keyword = '' OR LOWER(b.title) LIKE LOWER(CONCAT('%',:keyword,'%')) " +
           "       OR LOWER(s.supplier) LIKE LOWER(CONCAT('%',:keyword,'%'))) " +
           "AND (:status IS NULL OR :status = '' OR CAST(s.status AS string) = :status)")
    Page<StockLot> findByFilters(@Param("keyword") String keyword,
                                 @Param("status") String status,
                                 Pageable pageable);

    long countByStatus(StockLotStatus status);
}
