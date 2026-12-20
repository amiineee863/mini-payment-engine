package com.minipay.domain.fraud;

import java.util.Optional;
import java.util.Set;

import com.minipay.domain.payment.Payment;

public class BlockedCountryCheck implements FraudCheck {

    private final Set<String> blocked;

    public BlockedCountryCheck(Set<String> blocked) {
        this.blocked = Set.copyOf(blocked);
    }

    @Override
    public Optional<String> findProblem(Payment payment) {
        return blocked.contains(payment.country())
                ? Optional.of("country " + payment.country() + " is blocked")
                : Optional.empty();
    }
}
