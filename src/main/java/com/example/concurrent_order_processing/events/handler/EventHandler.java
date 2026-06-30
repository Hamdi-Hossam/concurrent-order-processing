package com.example.concurrent_order_processing.events.handler;

import com.example.concurrent_order_processing.events.model.EventEnvelope;
import com.example.concurrent_order_processing.events.model.EventType;

public interface EventHandler {

    EventType supports();

    void handle(EventEnvelope envelope);

}
