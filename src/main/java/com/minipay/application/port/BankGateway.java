package com.minipay.application.port;

import com.minipay.domain.money.Money;
import com.minipay.domain.payment.Payment;
import com.minipay.domain.payment.PaymentMethod;

/**
 * What we need from a bank, in our own words. Every real bank API is different, the adapters translate.
 * All methods throw {@link BankUnavailableException} when the bank does not answer.
 */
public interface BankGateway {

    boolean supports(PaymentMethod method);

    BankAnswer authorize(Payment payment);

    void capture(Payment payment);

    void cancel(Payment payment);

    void refund(Payment payment, Money amount);
}
