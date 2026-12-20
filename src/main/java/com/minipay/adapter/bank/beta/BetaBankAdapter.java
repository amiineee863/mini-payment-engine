package com.minipay.adapter.bank.beta;

import org.springframework.stereotype.Component;

import com.minipay.adapter.bank.beta.BetaBankClient.BetaBankException;
import com.minipay.adapter.bank.beta.BetaBankClient.Problem;
import com.minipay.application.port.BankAnswer;
import com.minipay.application.port.BankGateway;
import com.minipay.application.port.BankUnavailableException;
import com.minipay.domain.money.Money;
import com.minipay.domain.payment.Payment;
import com.minipay.domain.payment.PaymentMethod;

@Component
public class BetaBankAdapter implements BankGateway {

    private final BetaBankClient client;

    public BetaBankAdapter(BetaBankClient client) {
        this.client = client;
    }

    @Override
    public boolean supports(PaymentMethod method) {
        return method == PaymentMethod.TRANSFER || method == PaymentMethod.WALLET;
    }

    @Override
    public BankAnswer authorize(Payment payment) {
        try {
            var order = new BetaBankClient.Order(payment.id().toString(), text(payment.amount()), "EUR");
            return new BankAnswer.Approved(client.open(order));
        } catch (BetaBankException e) {
            if (e.problem() == Problem.NOT_ENOUGH_MONEY) {
                return new BankAnswer.Refused("insufficient funds");
            }
            throw unavailable(e);
        }
    }

    @Override
    public void capture(Payment payment) {
        try {
            client.confirm(payment.bankReference());
        } catch (BetaBankException e) {
            throw unavailable(e);
        }
    }

    @Override
    public void cancel(Payment payment) {
        try {
            client.drop(payment.bankReference());
        } catch (BetaBankException e) {
            throw unavailable(e);
        }
    }

    @Override
    public void refund(Payment payment, Money amount) {
        try {
            client.giveBack(payment.bankReference(), text(amount));
        } catch (BetaBankException e) {
            throw unavailable(e);
        }
    }

    private static String text(Money money) {
        return money.amount().toPlainString().replace('.', ',');
    }

    private static BankUnavailableException unavailable(BetaBankException e) {
        return new BankUnavailableException("Beta bank problem: " + e.problem());
    }
}
