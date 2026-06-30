package com.example.concurrent_order_processing.payment.repository;

import com.example.concurrent_order_processing.payment.entity.Payment;
import com.example.concurrent_order_processing.payment.enums.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByIdempotencyKey(UUID idempotencyKey);

    Optional<Payment> findByOrderId(UUID orderId);

    long countByStatus(PaymentStatus status);

    @Query("""
       select coalesce(sum(p.amount), 0)
       from Payment p
       where p.status = :status
       """)
    BigDecimal sumAmountByStatus(@Param("status") PaymentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
       select p
       from Payment p
       where p.order.id = :orderId
       """)
    Optional<Payment> findByOrderIdForUpdate(@Param("orderId") UUID orderId);
}