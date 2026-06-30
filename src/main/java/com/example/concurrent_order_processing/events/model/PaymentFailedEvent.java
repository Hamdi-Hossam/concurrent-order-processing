package com.example.concurrent_order_processing.events.model;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentFailedEvent(

        UUID paymentId,

        UUID orderId,

        BigDecimal amount

) {
}
