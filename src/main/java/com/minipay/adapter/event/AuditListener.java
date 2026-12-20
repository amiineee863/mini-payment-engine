package com.minipay.adapter.event;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.minipay.application.port.AuditLog;
import com.minipay.domain.event.PaymentEvent;

/** Runs inside the transaction: a payment must never change without its line in the audit log. */
@Component
class AuditListener {

    private final AuditLog audit;

    AuditListener(AuditLog audit) {
        this.audit = audit;
    }

    @EventListener
    void on(PaymentEvent event) {
        switch (event) {
            case PaymentEvent.Created e -> audit.add(e.paymentId(), "CREATED", null);
            case PaymentEvent.Authorized e -> audit.add(e.paymentId(), "AUTHORIZED", e.bankReference());
            case PaymentEvent.Declined e -> audit.add(e.paymentId(), "DECLINED", e.reason());
            case PaymentEvent.Captured e -> audit.add(e.paymentId(), "CAPTURED", e.amount() + ", fee " + e.fee());
            case PaymentEvent.Cancelled e -> audit.add(e.paymentId(), "CANCELLED", null);
            case PaymentEvent.Refunded e -> audit.add(e.paymentId(), "REFUNDED", e.amount().toString());
        }
    }
}
