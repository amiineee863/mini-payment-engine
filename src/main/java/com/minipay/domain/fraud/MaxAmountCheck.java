package com.minipay.domain.fraud;

import java.util.Optional;

import com.minipay.domain.money.Money;
import com.minipay.domain.payment.Payment;

public class MaxAmountCheck implements FraudCheck {

    private final Money max;

    public MaxAmountCheck(Money max) {
        this.max = max;
    }

    @Override
    public Optional<String> findProblem(Payment payment) {
        return payment.amount().isGreaterThan(max)
                ? Optional.of("amount over " + max)
                : Optional.empty();
    }
}
