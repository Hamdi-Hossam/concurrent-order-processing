package com.example.concurrent_order_processing.payment.gateway;

import java.math.BigDecimal;
import java.util.UUID;

public interface PaymentGateway {

    PaymentResult charge(
            UUID paymentId,
            BigDecimal amount
    );

}
