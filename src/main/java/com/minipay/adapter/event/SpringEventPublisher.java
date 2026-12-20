package com.minipay.adapter.event;

import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.minipay.application.port.EventPublisher;
import com.minipay.domain.event.PaymentEvent;

@Component
class SpringEventPublisher implements EventPublisher {

    private final ApplicationEventPublisher spring;

    SpringEventPublisher(ApplicationEventPublisher spring) {
        this.spring = spring;
    }

    @Override
    public void publish(List<PaymentEvent> events) {
        events.forEach(spring::publishEvent);
    }
}
