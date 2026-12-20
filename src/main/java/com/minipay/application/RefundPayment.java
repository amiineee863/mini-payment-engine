package com.minipay.application;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.minipay.application.port.EventPublisher;
import com.minipay.application.port.PaymentRepository;
import com.minipay.domain.money.Money;
import com.minipay.domain.payment.Payment;

@Service
public class RefundPayment {

    private final PaymentRepository payments;
    private final BankRouter banks;
    private final IdempotencyGuard idempotency;
    private final EventPublisher events;

    public RefundPayment(PaymentRepository payments, BankRouter banks, IdempotencyGuard idempotency,
                         EventPublisher events) {
        this.payments = payments;
        this.banks = banks;
        this.idempotency = idempotency;
        this.events = events;
    }

    /** Needs a key, unlike capture: two partial refunds of 10 euros are both valid for the state machine. */
    @Transactional
    public Payment handle(String idempotencyKey, UUID id, Money amount) {
        Optional<UUID> previous = idempotency.findPrevious(idempotencyKey, "refund " + id + " " + amount, id);
        Payment payment = payments.findAndLock(id).orElseThrow(() -> new PaymentNotFoundException(id));
        if (previous.isPresent()) {
            return payment;
        }

        payment.refund(amount);
        banks.bankFor(payment).refund(payment, amount);

        payments.save(payment);
        events.publish(payment.pullEvents());
        return payment;
    }
}
