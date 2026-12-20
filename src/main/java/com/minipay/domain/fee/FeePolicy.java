package com.minipay.domain.fee;

import com.minipay.domain.money.Money;
import com.minipay.domain.payment.PaymentMethod;

/** Strategy pattern: one way to compute the fee per payment method. */
public interface FeePolicy {

    PaymentMethod method();

    Money feeFor(Money amount);
}
