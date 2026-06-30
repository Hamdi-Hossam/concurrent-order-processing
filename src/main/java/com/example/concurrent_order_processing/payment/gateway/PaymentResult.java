package com.example.concurrent_order_processing.payment.gateway;

public record PaymentResult(

        boolean success,

        String transactionReference

) {
}
