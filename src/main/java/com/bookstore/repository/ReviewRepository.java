package com.bookstore.repository;

import com.bookstore.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    @Query("SELECT r FROM Review r LEFT JOIN FETCH r.user WHERE r.book.id = :bookId AND r.isVisible = true ORDER BY r.createdAt DESC")
    List<Review> findByBookIdOrderByCreatedAtDesc(@Param("bookId") Long bookId);

    Optional<Review> findByBookIdAndUserId(Long bookId, Long userId);

    @Query(value = "SELECT r FROM Review r WHERE " +
           "(?1 = '' OR LOWER(r.user.firstName) LIKE LOWER(CONCAT('%', ?1, '%')) OR LOWER(r.user.lastName) LIKE LOWER(CONCAT('%', ?1, '%')) OR LOWER(r.book.title) LIKE LOWER(CONCAT('%', ?1, '%')) OR LOWER(r.comment) LIKE LOWER(CONCAT('%', ?1, '%'))) AND " +
           "(?2 IS NULL OR r.rating = ?2)",
           countQuery = "SELECT COUNT(r) FROM Review r WHERE " +
           "(?1 = '' OR LOWER(r.user.firstName) LIKE LOWER(CONCAT('%', ?1, '%')) OR LOWER(r.user.lastName) LIKE LOWER(CONCAT('%', ?1, '%')) OR LOWER(r.book.title) LIKE LOWER(CONCAT('%', ?1, '%')) OR LOWER(r.comment) LIKE LOWER(CONCAT('%', ?1, '%'))) AND " +
           "(?2 IS NULL OR r.rating = ?2)")
    Page<Review> findByFilters(String keyword, Integer rating, Pageable pageable);
}
