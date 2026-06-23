package com.bookstore.repository;

import com.bookstore.entity.ShoppingSession;
import com.bookstore.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ShoppingSessionRepository extends JpaRepository<ShoppingSession, Long> {
    Optional<ShoppingSession> findByUser(User user);
}

