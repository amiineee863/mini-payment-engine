package com.minipay.domain.fee;

import java.math.BigDecimal;

import com.minipay.domain.money.Money;
import com.minipay.domain.payment.PaymentMethod;

public class CardFee implements FeePolicy {

    private static final BigDecimal RATE = new BigDecimal("1.4");
    private static final Money FIXED_PART = Money.euros("0.25");

    @Override
    public PaymentMethod method() {
        return PaymentMethod.CARD;
    }

    @Override
    public Money feeFor(Money amount) {
        return amount.percent(RATE).plus(FIXED_PART);
    }
}
