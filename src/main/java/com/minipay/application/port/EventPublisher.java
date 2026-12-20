package com.minipay.application.port;

import java.util.List;

import com.minipay.domain.event.PaymentEvent;

@FunctionalInterface
public interface EventPublisher {

    void publish(List<PaymentEvent> events);
}
