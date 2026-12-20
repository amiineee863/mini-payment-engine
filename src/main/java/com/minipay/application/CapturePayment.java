package com.minipay.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.minipay.application.port.EventPublisher;
import com.minipay.application.port.PaymentRepository;
import com.minipay.domain.payment.Payment;

@Service
public class CapturePayment {

    private final PaymentRepository payments;
    private final BankRouter banks;
    private final EventPublisher events;

    public CapturePayment(PaymentRepository payments, BankRouter banks, EventPublisher events) {
        this.payments = payments;
        this.banks = banks;
        this.events = events;
    }

    @Transactional
    public Payment handle(UUID id) {
        Payment payment = payments.findAndLock(id).orElseThrow(() -> new PaymentNotFoundException(id));

        // our rules first: if the capture is forbidden, the bank must not be called
        payment.capture();
        banks.bankFor(payment).capture(payment);

        payments.save(payment);
        events.publish(payment.pullEvents());
        return payment;
    }
}
