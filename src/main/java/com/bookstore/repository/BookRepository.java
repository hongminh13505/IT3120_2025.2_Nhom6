package com.bookstore.repository;

import com.bookstore.entity.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookRepository extends JpaRepository<Book, Long> {
    List<Book> findAllByIsActiveTrue();

    Optional<Book> findBySlug(String slug);

    @org.springframework.data.jpa.repository.Query("SELECT b FROM Book b WHERE b.publisher.slug = :publisherSlug AND b.isActive = true")
    List<Book> findAllByPublisherSlugAndIsActiveTrue(
            @org.springframework.data.repository.query.Param("publisherSlug") String publisherSlug);

    @org.springframework.data.jpa.repository.Query("SELECT b FROM Book b JOIN b.categories c WHERE c.slug = :categorySlug AND b.isActive = true")
    Page<Book> findAllByCategorySlugAndIsActiveTrue(
            @org.springframework.data.repository.query.Param("categorySlug") String categorySlug, Pageable pageable);

    Optional<Book> findFirstByTitleIgnoreCase(String title);

    Page<Book> findByTitleContainingIgnoreCaseAndIsActiveTrue(String title, Pageable pageable);

    Page<Book> findByTitleContainingIgnoreCase(String title, Pageable pageable);

    long countByCategoriesId(Long categoryId);
    
    List<Book> findByCategoriesId(Long categoryId);
}
