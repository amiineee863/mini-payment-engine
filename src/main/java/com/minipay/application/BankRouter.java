package com.minipay.application;

import java.util.List;

import org.springframework.stereotype.Component;

import com.minipay.application.port.BankGateway;
import com.minipay.domain.payment.Payment;

@Component
public class BankRouter {

    private final List<BankGateway> banks;

    public BankRouter(List<BankGateway> banks) {
        this.banks = banks;
    }

    public BankGateway bankFor(Payment payment) {
        return banks.stream()
                .filter(bank -> bank.supports(payment.method()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No bank for " + payment.method()));
    }
}
