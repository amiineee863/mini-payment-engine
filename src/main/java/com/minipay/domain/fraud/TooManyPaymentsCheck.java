package com.minipay.domain.fraud;

import java.time.Duration;
import java.util.Optional;

import com.minipay.domain.payment.Payment;

public class TooManyPaymentsCheck implements FraudCheck {

    private final PaymentCounter counter;
    private final int max;
    private final Duration window;

    public TooManyPaymentsCheck(PaymentCounter counter, int max, Duration window) {
        this.counter = counter;
        this.max = max;
        this.window = window;
    }

    @Override
    public Optional<String> findProblem(Payment payment) {
        // the current payment is already saved, so it is part of the count
        long count = counter.countCreatedBetween(
                payment.customerId(), payment.createdAt().minus(window), payment.createdAt());
        return count > max
                ? Optional.of("more than " + max + " payments in " + window.toSeconds() + "s")
                : Optional.empty();
    }
}
