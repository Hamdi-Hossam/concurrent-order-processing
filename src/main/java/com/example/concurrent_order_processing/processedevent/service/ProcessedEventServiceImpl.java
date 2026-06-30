package com.example.concurrent_order_processing.processedevent.service;

import com.example.concurrent_order_processing.processedevent.repository.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProcessedEventServiceImpl implements ProcessedEventService {

    private final ProcessedEventRepository processedEventRepository;

    @Override
    public boolean tryMarkAsProcessed(UUID eventId) {
        return processedEventRepository.insertIfAbsent(eventId) == 1;
    }
}