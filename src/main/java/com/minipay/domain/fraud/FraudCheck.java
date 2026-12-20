package com.minipay.domain.fraud;

import java.util.Optional;

import com.minipay.domain.payment.Payment;

@FunctionalInterface
public interface FraudCheck {

    /** @return why the payment is refused, or empty if this check has nothing to say */
    Optional<String> findProblem(Payment payment);
}
