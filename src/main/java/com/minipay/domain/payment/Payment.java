package com.minipay.domain.payment;

import java.time.Instant;
import java.util.UUID;

import com.minipay.domain.money.Money;

public class Payment {

    private static final String ONLY_CURRENCY = "EUR";

    private final UUID id;
    private final String customerId;
    private final String country;
    private final Money amount;
    private final PaymentMethod method;
    private final Money fee;
    private final Instant createdAt;

    private PaymentState state = new PaymentState.Created();
    private Money refunded = Money.euros("0");
    private String bankReference;
    private String declineReason;

    private Payment(UUID id, String customerId, String country, Money amount, PaymentMethod method, Money fee,
                    Instant createdAt) {
        this.id = id;
        this.customerId = customerId;
        this.country = country;
        this.amount = amount;
        this.method = method;
        this.fee = fee;
        this.createdAt = createdAt;
    }

    public static Payment create(UUID id, String customerId, String country, Money amount, PaymentMethod method,
                                 Money fee, Instant createdAt) {
        if (!amount.currency().getCurrencyCode().equals(ONLY_CURRENCY)) {
            throw new IllegalArgumentException("Only " + ONLY_CURRENCY + " payments are accepted");
        }
        if (amount.isZero()) {
            throw new IllegalArgumentException("The amount must be greater than zero");
        }
        return new Payment(id, customerId, country, amount, method, fee, createdAt);
    }

    public void authorize(String bankReference) {
        state = state.authorize();
        this.bankReference = bankReference;
    }

    public void decline(String reason) {
        state = state.decline();
        this.declineReason = reason;
    }

    public void capture() {
        state = state.capture();
    }

    public void cancel() {
        state = state.cancel();
    }

    public void refund(Money refund) {
        Money left = amount.minus(refunded);
        PaymentState next = state.refund(refund.equals(left));
        if (refund.isZero()) {
            throw new InvalidRefundException("The refund must be greater than zero");
        }
        if (refund.isGreaterThan(left)) {
            throw new InvalidRefundException("Cannot refund " + refund + ", only " + left + " left");
        }
        refunded = refunded.plus(refund);
        state = next;
    }

    public UUID id() { return id; }

    public String customerId() { return customerId; }

    public String country() { return country; }

    public Money amount() { return amount; }

    public PaymentMethod method() { return method; }

    public Money fee() { return fee; }

    public Instant createdAt() { return createdAt; }

    public PaymentStatus status() { return state.status(); }

    public Money refunded() { return refunded; }

    public String bankReference() { return bankReference; }

    public String declineReason() { return declineReason; }
}
