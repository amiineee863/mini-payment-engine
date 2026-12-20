package com.minipay.application;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.minipay.application.port.BankAnswer;
import com.minipay.application.port.EventPublisher;
import com.minipay.application.port.PaymentRepository;
import com.minipay.domain.fraud.FraudCheckChain;
import com.minipay.domain.payment.Payment;

@Service
public class AuthorizePayment {

    private final PaymentRepository payments;
    private final BankRouter banks;
    private final FraudCheckChain fraud;
    private final EventPublisher events;

    public AuthorizePayment(PaymentRepository payments, BankRouter banks, FraudCheckChain fraud,
                            EventPublisher events) {
        this.payments = payments;
        this.banks = banks;
        this.fraud = fraud;
        this.events = events;
    }

    @Transactional
    public Payment handle(UUID id) {
        Payment payment = payments.findAndLock(id).orElseThrow(() -> new PaymentNotFoundException(id));
        payment.checkCanBeAuthorized();

        Optional<String> problem = fraud.findProblem(payment);
        if (problem.isPresent()) {
            payment.decline("fraud check: " + problem.get());
        } else {
            switch (banks.bankFor(payment).authorize(payment)) {
                case BankAnswer.Approved approved -> payment.authorize(approved.reference());
                case BankAnswer.Refused refused -> payment.decline(refused.reason());
            }
        }

        payments.save(payment);
        events.publish(payment.pullEvents());
        return payment;
    }
}
