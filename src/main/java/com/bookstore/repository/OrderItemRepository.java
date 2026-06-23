package com.bookstore.repository;

import com.bookstore.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.bookstore.entity.Book;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    
    @Query("SELECT oi.book FROM OrderItem oi JOIN oi.order o WHERE o.createdAt >= :startDate GROUP BY oi.book ORDER BY SUM(oi.quantity) DESC")
    List<Book> findTopSellingBooks(@Param("startDate") LocalDateTime startDate, Pageable pageable);
}
