package com.minipay.domain.fee;

import java.math.BigDecimal;

import com.minipay.domain.money.Money;
import com.minipay.domain.payment.PaymentMethod;

public class WalletFee implements FeePolicy {

    private static final BigDecimal RATE = new BigDecimal("2.9");
    private static final Money MAX = Money.euros("20");

    @Override
    public PaymentMethod method() {
        return PaymentMethod.WALLET;
    }

    @Override
    public Money feeFor(Money amount) {
        Money fee = amount.percent(RATE);
        return fee.isGreaterThan(MAX) ? MAX : fee;
    }
}
