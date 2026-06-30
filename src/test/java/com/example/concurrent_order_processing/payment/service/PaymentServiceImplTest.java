package com.example.concurrent_order_processing.payment.service;

import com.example.concurrent_order_processing.common.exception.ResourceNotFoundException;
import com.example.concurrent_order_processing.events.model.*;
import com.example.concurrent_order_processing.order.entity.Order;
import com.example.concurrent_order_processing.outbox.service.OutboxService;
import com.example.concurrent_order_processing.payment.entity.Payment;
import com.example.concurrent_order_processing.payment.enums.PaymentStatus;
import com.example.concurrent_order_processing.payment.gateway.PaymentGateway;
import com.example.concurrent_order_processing.payment.gateway.PaymentResult;
import com.example.concurrent_order_processing.payment.repository.PaymentRepository;
import com.example.concurrent_order_processing.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OutboxService outboxService;

    @Mock
    private PaymentGateway paymentGateway;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    @Test
    void shouldCompletePaymentAndPublishPaymentCompletedEventWhenGatewaySucceeds() {

        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();

        BigDecimal amount = BigDecimal.valueOf(50000);

        User user = new User();
        ReflectionTestUtils.setField(user, "id", userId);

        Order order = new Order();
        ReflectionTestUtils.setField(order, "id", orderId);
        order.setUser(user);

        Payment payment = new Payment();
        ReflectionTestUtils.setField(payment, "id", paymentId);
        payment.setOrder(order);
        payment.setAmount(amount);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setIdempotencyKey(idempotencyKey);

        OrderCreatedEvent event = new OrderCreatedEvent(
                orderId,
                userId,
                amount
        );

        when(paymentRepository.findByOrderIdForUpdate(orderId))
                .thenReturn(Optional.of(payment));

        when(paymentGateway.charge(idempotencyKey, payment.getAmount()))
                .thenReturn(new PaymentResult(true, "tx-123"));

        when(paymentRepository.save(payment))
                .thenReturn(payment);

        paymentService.processPayment(event);

        assertThat(payment.getStatus())
                .isEqualTo(PaymentStatus.COMPLETED);

        assertThat(payment.getTransactionReference())
                .isEqualTo("tx-123");

        verify(paymentRepository)
                .save(payment);

        ArgumentCaptor<PaymentCompletedEvent> eventCaptor =
                ArgumentCaptor.forClass(PaymentCompletedEvent.class);

        verify(outboxService).saveEvent(
                eq(AggregateType.ORDER),
                eq(orderId),
                eq(EventType.PAYMENT_COMPLETED),
                eventCaptor.capture()
        );

        PaymentCompletedEvent capturedEvent = eventCaptor.getValue();

        assertThat(capturedEvent.paymentId()).isEqualTo(paymentId);
        assertThat(capturedEvent.orderId()).isEqualTo(orderId);
        assertThat(capturedEvent.userId()).isEqualTo(userId);
        assertThat(capturedEvent.amount()).isEqualByComparingTo(amount);
        assertThat(capturedEvent.transactionReference()).isEqualTo("tx-123");
    }

    @Test
    void shouldFailPaymentAndPublishPaymentFailedEventWhenGatewayFails() {

        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();

        BigDecimal amount = BigDecimal.valueOf(50000);

        User user = new User();
        ReflectionTestUtils.setField(user, "id", userId);

        Order order = new Order();
        ReflectionTestUtils.setField(order, "id", orderId);
        order.setUser(user);

        Payment payment = new Payment();
        ReflectionTestUtils.setField(payment, "id", paymentId);
        payment.setOrder(order);
        payment.setAmount(amount);
        payment.setIdempotencyKey(idempotencyKey);
        payment.setStatus(PaymentStatus.PENDING);

        OrderCreatedEvent event = new OrderCreatedEvent(
                orderId,
                userId,
                amount
        );

        when(paymentRepository.findByOrderIdForUpdate(orderId))
                .thenReturn(Optional.of(payment));

        when(paymentGateway.charge(idempotencyKey, payment.getAmount()))
                .thenReturn(new PaymentResult(false, null));

        when(paymentRepository.save(payment))
                .thenReturn(payment);

        paymentService.processPayment(event);

        assertThat(payment.getStatus())
                .isEqualTo(PaymentStatus.FAILED);

        assertThat(payment.getTransactionReference())
                .isNull();

        verify(paymentRepository)
                .save(payment);

        ArgumentCaptor<PaymentFailedEvent> eventCaptor =
                ArgumentCaptor.forClass(PaymentFailedEvent.class);

        verify(outboxService).saveEvent(
                eq(AggregateType.ORDER),
                eq(orderId),
                eq(EventType.PAYMENT_FAILED),
                eventCaptor.capture()
        );

        PaymentFailedEvent capturedEvent = eventCaptor.getValue();

        assertThat(capturedEvent.paymentId()).isEqualTo(paymentId);
        assertThat(capturedEvent.orderId()).isEqualTo(orderId);
        assertThat(capturedEvent.amount()).isEqualByComparingTo(amount);
    }

    @Test
    void shouldThrowExceptionWhenPaymentDoesNotExistWhileProcessingPayment() {

        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        OrderCreatedEvent event = new OrderCreatedEvent(
                orderId,
                userId,
                BigDecimal.valueOf(50000)
        );

        when(paymentRepository.findByOrderIdForUpdate(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> paymentService.processPayment(event)
        );

        verify(paymentGateway, never())
                .charge(any(UUID.class), any(BigDecimal.class));

        verify(paymentRepository, never())
                .save(any(Payment.class));

        verify(outboxService, never())
                .saveEvent(any(), any(), any(), any());
    }

    @Test
    void shouldCreatePendingPayment() {

        UUID orderId = UUID.randomUUID();
        BigDecimal amount = BigDecimal.valueOf(50000);

        Order order = new Order();
        ReflectionTestUtils.setField(order, "id", orderId);

        paymentService.createPendingPayment(order, amount);

        ArgumentCaptor<Payment> paymentCaptor =
                ArgumentCaptor.forClass(Payment.class);

        verify(paymentRepository)
                .save(paymentCaptor.capture());

        Payment savedPayment = paymentCaptor.getValue();

        assertThat(savedPayment.getOrder()).isEqualTo(order);
        assertThat(savedPayment.getAmount()).isEqualByComparingTo(amount);
        assertThat(savedPayment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(savedPayment.getIdempotencyKey()).isNotNull();
    }
}