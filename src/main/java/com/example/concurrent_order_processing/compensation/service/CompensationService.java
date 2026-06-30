package com.example.concurrent_order_processing.compensation.service;

import com.example.concurrent_order_processing.events.model.PaymentFailedEvent;

public interface CompensationService {

    void compensatePaymentFailure(PaymentFailedEvent event);
}