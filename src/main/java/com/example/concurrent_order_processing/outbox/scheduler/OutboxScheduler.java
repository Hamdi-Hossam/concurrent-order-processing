package com.example.concurrent_order_processing.outbox.scheduler;


import com.example.concurrent_order_processing.outbox.service.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OutboxScheduler {

    private final OutboxService outboxService;

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {
        outboxService.publishPendingEvents();
    }
}
