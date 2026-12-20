package com.minipay.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.minipay.application.port.EventPublisher;
import com.minipay.application.port.PaymentRepository;
import com.minipay.domain.payment.Payment;

@Service
public class CancelPayment {

    private final PaymentRepository payments;
    private final BankRouter banks;
    private final EventPublisher events;

    public CancelPayment(PaymentRepository payments, BankRouter banks, EventPublisher events) {
        this.payments = payments;
        this.banks = banks;
        this.events = events;
    }

    @Transactional
    public Payment handle(UUID id) {
        Payment payment = payments.findAndLock(id).orElseThrow(() -> new PaymentNotFoundException(id));

        payment.cancel();
        if (payment.isKnownByTheBank()) {
            banks.bankFor(payment).cancel(payment);
        }

        payments.save(payment);
        events.publish(payment.pullEvents());
        return payment;
    }
}
