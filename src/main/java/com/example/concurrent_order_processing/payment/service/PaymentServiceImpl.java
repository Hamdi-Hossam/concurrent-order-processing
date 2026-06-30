package com.example.concurrent_order_processing.payment.service;

import com.example.concurrent_order_processing.common.exception.ResourceNotFoundException;
import com.example.concurrent_order_processing.events.model.AggregateType;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.events.model.OrderCreatedEvent;
import com.example.concurrent_order_processing.events.model.PaymentCompletedEvent;
import com.example.concurrent_order_processing.events.model.PaymentFailedEvent;
import com.example.concurrent_order_processing.order.entity.Order;
import com.example.concurrent_order_processing.outbox.service.OutboxService;
import com.example.concurrent_order_processing.payment.entity.Payment;
import com.example.concurrent_order_processing.payment.enums.PaymentStatus;
import com.example.concurrent_order_processing.payment.gateway.PaymentGateway;
import com.example.concurrent_order_processing.payment.gateway.PaymentResult;
import com.example.concurrent_order_processing.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OutboxService outboxService;
    private final PaymentGateway paymentGateway;

    @Override
    public void createPendingPayment(
            Order order,
            BigDecimal amount
    ) {
        Payment payment = createPendingPaymentEntity(order, amount);

        paymentRepository.save(payment);
    }

    @Override
    public void processPayment(OrderCreatedEvent event) {
        log.info("Processing payment for orderId={}", event.orderId());

        Payment payment = findPaymentForUpdate(event.orderId());

        if (isAlreadyProcessed(payment)) {
            log.info(
                    "Payment already processed. orderId={}, paymentId={}, status={}",
                    event.orderId(),
                    payment.getId(),
                    payment.getStatus()
            );
            return;
        }

        PaymentResult result = chargePayment(payment);

        applyPaymentResult(payment, result);

        paymentRepository.save(payment);

        publishPaymentEvent(payment);
    }

    private Payment createPendingPaymentEntity(
            Order order,
            BigDecimal amount
    ) {
        Payment payment = new Payment();

        payment.setOrder(order);
        payment.setAmount(amount);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setIdempotencyKey(UUID.randomUUID());

        return payment;
    }

    private Payment findPaymentForUpdate(UUID orderId) {
        return paymentRepository.findByOrderIdForUpdate(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Payment not found"));
    }

    private boolean isAlreadyProcessed(Payment payment) {
        return payment.getStatus() != PaymentStatus.PENDING;
    }

    private PaymentResult chargePayment(Payment payment) {
        return paymentGateway.charge(
                payment.getIdempotencyKey(),
                payment.getAmount()
        );
    }

    private void applyPaymentResult(
            Payment payment,
            PaymentResult result
    ) {
        if (result.success()) {
            markPaymentAsCompleted(payment, result);
            return;
        }

        markPaymentAsFailed(payment);
    }

    private void markPaymentAsCompleted(
            Payment payment,
            PaymentResult result
    ) {
        payment.setStatus(PaymentStatus.COMPLETED);
        payment.setTransactionReference(result.transactionReference());
    }

    private void markPaymentAsFailed(Payment payment) {
        payment.setStatus(PaymentStatus.FAILED);
    }

    private void publishPaymentEvent(Payment payment) {
        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            publishPaymentCompletedEvent(payment);
            return;
        }

        publishPaymentFailedEvent(payment);
    }

    private void publishPaymentCompletedEvent(Payment payment) {
        outboxService.saveEvent(
                AggregateType.ORDER,
                payment.getOrder().getId(),
                EventType.PAYMENT_COMPLETED,
                new PaymentCompletedEvent(
                        payment.getId(),
                        payment.getOrder().getId(),
                        payment.getOrder().getUser().getId(),
                        payment.getAmount(),
                        payment.getTransactionReference()
                )
        );
    }

    private void publishPaymentFailedEvent(Payment payment) {
        outboxService.saveEvent(
                AggregateType.ORDER,
                payment.getOrder().getId(),
                EventType.PAYMENT_FAILED,
                new PaymentFailedEvent(
                        payment.getId(),
                        payment.getOrder().getId(),
                        payment.getAmount()
                )
        );
    }
}