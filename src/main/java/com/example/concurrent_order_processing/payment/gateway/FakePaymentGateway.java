package com.example.concurrent_order_processing.payment.gateway;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Random;
import java.util.UUID;

@Service
public class FakePaymentGateway
        implements PaymentGateway {

    private final Random random = new Random();

    @Override
    public PaymentResult charge(
            UUID paymentId,
            BigDecimal amount
    ) {

        boolean success =
                random.nextInt(100) < 80;

        if (success) {

            return new PaymentResult(
                    true,
                    UUID.randomUUID().toString()
            );
        }

        return new PaymentResult(
                false,
                null
        );
    }

}
