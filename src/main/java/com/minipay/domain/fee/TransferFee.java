package com.minipay.domain.fee;

import com.minipay.domain.money.Money;
import com.minipay.domain.payment.PaymentMethod;

public class TransferFee implements FeePolicy {

    private static final Money FIXED = Money.euros("0.30");

    @Override
    public PaymentMethod method() {
        return PaymentMethod.TRANSFER;
    }

    @Override
    public Money feeFor(Money amount) {
        return FIXED;
    }
}
