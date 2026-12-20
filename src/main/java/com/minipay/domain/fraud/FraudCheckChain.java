package com.minipay.domain.fraud;

import java.util.List;
import java.util.Optional;

import com.minipay.domain.payment.Payment;

/**
 * Chain of Responsibility, with a list instead of the classic "next" field in each check:
 * the checks don't know each other and the order is visible in one place (DomainConfig).
 */
public class FraudCheckChain {

    private final List<FraudCheck> checks;

    public FraudCheckChain(List<FraudCheck> checks) {
        this.checks = List.copyOf(checks);
    }

    public Optional<String> findProblem(Payment payment) {
        for (FraudCheck check : checks) {
            Optional<String> problem = check.findProblem(payment);
            if (problem.isPresent()) {
                return problem;
            }
        }
        return Optional.empty();
    }
}
