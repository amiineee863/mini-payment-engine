package com.minipay.adapter.bank.alpha;

import org.springframework.stereotype.Component;

import com.minipay.application.port.BankAnswer;
import com.minipay.application.port.BankGateway;
import com.minipay.application.port.BankUnavailableException;
import com.minipay.domain.money.Money;
import com.minipay.domain.payment.Payment;
import com.minipay.domain.payment.PaymentMethod;

/** Adapter pattern: translates our calls to Alpha's cents and codes. */
@Component
public class AlphaBankAdapter implements BankGateway {

    private static final String OK = "00";
    private static final String INSUFFICIENT_FUNDS = "51";

    private final AlphaBankClient client;

    public AlphaBankAdapter(AlphaBankClient client) {
        this.client = client;
    }

    @Override
    public boolean supports(PaymentMethod method) {
        return method == PaymentMethod.CARD;
    }

    @Override
    public BankAnswer authorize(Payment payment) {
        var response = client.debit(payment.id().toString(), cents(payment.amount()));
        return switch (response.code()) {
            case OK -> new BankAnswer.Approved(response.transactionId());
            case INSUFFICIENT_FUNDS -> new BankAnswer.Refused("insufficient funds");
            default -> throw unavailable(response);
        };
    }

    @Override
    public void capture(Payment payment) {
        requireOk(client.settle(payment.bankReference()));
    }

    @Override
    public void cancel(Payment payment) {
        requireOk(client.reverse(payment.bankReference()));
    }

    @Override
    public void refund(Payment payment, Money amount) {
        requireOk(client.credit(payment.bankReference(), cents(amount)));
    }

    private static long cents(Money money) {
        return money.amount().movePointRight(2).longValueExact();
    }

    private static void requireOk(AlphaBankClient.Response response) {
        if (!OK.equals(response.code())) {
            throw unavailable(response);
        }
    }

    private static BankUnavailableException unavailable(AlphaBankClient.Response response) {
        return new BankUnavailableException("Alpha bank answered with code " + response.code());
    }
}
