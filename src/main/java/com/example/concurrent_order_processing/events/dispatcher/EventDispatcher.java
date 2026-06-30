package com.example.concurrent_order_processing.events.dispatcher;

import com.example.concurrent_order_processing.events.model.EventEnvelope;

public interface EventDispatcher {

    void dispatch(EventEnvelope envelope);

}
