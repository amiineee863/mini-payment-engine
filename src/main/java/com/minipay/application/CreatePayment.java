package com.minipay.application;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.minipay.application.port.EventPublisher;
import com.minipay.application.port.PaymentRepository;
import com.minipay.domain.fee.FeeCalculator;
import com.minipay.domain.money.Money;
import com.minipay.domain.payment.Payment;
import com.minipay.domain.payment.PaymentMethod;

@Service
public class CreatePayment {

    public record Command(String customerId, String country, Money amount, PaymentMethod method) {}

    private final PaymentRepository payments;
    private final IdempotencyGuard idempotency;
    private final FeeCalculator fees;
    private final EventPublisher events;
    private final Clock clock;

    public CreatePayment(PaymentRepository payments, IdempotencyGuard idempotency, FeeCalculator fees,
                         EventPublisher events, Clock clock) {
        this.payments = payments;
        this.idempotency = idempotency;
        this.fees = fees;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public Payment handle(String idempotencyKey, Command command) {
        UUID id = UUID.randomUUID();
        Optional<UUID> previous = idempotency.findPrevious(idempotencyKey, "create " + command, id);
        if (previous.isPresent()) {
            return payments.find(previous.get()).orElseThrow();
        }

        Money fee = fees.feeFor(command.method(), command.amount());
        // postgres keeps microseconds, java gives nanoseconds
        var now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        Payment payment = Payment.create(id, command.customerId(), command.country(), command.amount(),
                command.method(), fee, now);

        payments.save(payment);
        events.publish(payment.pullEvents());
        return payment;
    }
}
