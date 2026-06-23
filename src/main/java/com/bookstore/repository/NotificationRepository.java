package com.bookstore.repository;

import com.bookstore.entity.Notification;
import com.bookstore.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    @org.springframework.data.jpa.repository.Query("SELECT n FROM Notification n WHERE n.user = :user OR n.user IS NULL ORDER BY n.createdAt DESC")
    List<Notification> findByUserOrGlobalOrderByCreatedAtDesc(@org.springframework.data.repository.query.Param("user") User user);
    
    @org.springframework.data.jpa.repository.Query("SELECT n FROM Notification n WHERE n.user = :user OR n.user IS NULL ORDER BY n.createdAt DESC")
    List<Notification> findTop5ByUserOrGlobalOrderByCreatedAtDesc(@org.springframework.data.repository.query.Param("user") User user, org.springframework.data.domain.Pageable pageable);
    
    @org.springframework.data.jpa.repository.Query("SELECT COUNT(n) FROM Notification n WHERE n.user = :user AND n.isRead = false")
    int countByUserOrGlobalAndIsReadFalse(@org.springframework.data.repository.query.Param("user") User user);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("UPDATE Notification n SET n.isRead = true WHERE n.user = :user AND n.isRead = false")
    void markAllAsRead(@org.springframework.data.repository.query.Param("user") User user);
}
