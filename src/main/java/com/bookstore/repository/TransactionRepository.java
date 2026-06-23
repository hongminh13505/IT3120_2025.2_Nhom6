package com.bookstore.repository;

import com.bookstore.entity.Transaction;
import com.bookstore.entity.TransactionStatus;
import com.bookstore.entity.PaymentMethod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Optional<Transaction> findByOrderId(Long orderId);
    List<Transaction> findByStatus(TransactionStatus status);
    List<Transaction> findByPaymentMethod(PaymentMethod paymentMethod);

    @Query("SELECT t FROM Transaction t JOIN FETCH t.order LEFT JOIN FETCH t.order.user ORDER BY t.id DESC")
    List<Transaction> findAllWithOrderAndUser();
}
