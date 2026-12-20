package com.minipay.application;

import java.util.ArrayList;
import java.util.List;

import com.minipay.application.port.BankAnswer;
import com.minipay.application.port.BankGateway;
import com.minipay.application.port.BankUnavailableException;
import com.minipay.domain.money.Money;
import com.minipay.domain.payment.Payment;
import com.minipay.domain.payment.PaymentMethod;

class FakeBank implements BankGateway {

    final List<String> calls = new ArrayList<>();
    BankAnswer answer = new BankAnswer.Approved("REF-1");
    boolean down = false;

    @Override
    public boolean supports(PaymentMethod method) {
        return true;
    }

    @Override
    public BankAnswer authorize(Payment payment) {
        call("authorize");
        return answer;
    }

    @Override
    public void capture(Payment payment) {
        call("capture");
    }

    @Override
    public void cancel(Payment payment) {
        call("cancel");
    }

    @Override
    public void refund(Payment payment, Money amount) {
        call("refund " + amount);
    }

    private void call(String name) {
        if (down) {
            throw new BankUnavailableException("fake bank is down");
        }
        calls.add(name);
    }
}
