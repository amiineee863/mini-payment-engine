package com.minipay.domain.fee;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.minipay.domain.money.Money;
import com.minipay.domain.payment.PaymentMethod;

/** Picks the right policy. Adding a payment method does not change this class. */
public class FeeCalculator {

    private final Map<PaymentMethod, FeePolicy> policies = new EnumMap<>(PaymentMethod.class);

    public FeeCalculator(List<FeePolicy> policies) {
        policies.forEach(policy -> this.policies.put(policy.method(), policy));
        for (PaymentMethod method : PaymentMethod.values()) {
            if (!this.policies.containsKey(method)) {
                throw new IllegalStateException("No fee policy for " + method);
            }
        }
    }

    public Money feeFor(PaymentMethod method, Money amount) {
        Money fee = policies.get(method).feeFor(amount);
        return fee.isGreaterThan(amount) ? amount : fee;
    }
}
