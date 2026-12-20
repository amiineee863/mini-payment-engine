package com.minipay.domain.payment;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.minipay.domain.event.PaymentEvent;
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

    private final List<PaymentEvent> events = new ArrayList<>();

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
        Payment payment = new Payment(id, customerId, country, amount, method, fee, createdAt);
        payment.events.add(new PaymentEvent.Created(id));
        return payment;
    }

    public static Payment restore(PaymentSnapshot s) {
        Payment payment = new Payment(s.id(), s.customerId(), s.country(), s.amount(), s.method(), s.fee(),
                s.createdAt());
        payment.state = PaymentState.of(s.status());
        payment.refunded = s.refunded();
        payment.bankReference = s.bankReference();
        payment.declineReason = s.declineReason();
        return payment;
    }

    public PaymentSnapshot snapshot() {
        return new PaymentSnapshot(id, customerId, country, amount, method, fee, createdAt, status(), refunded,
                bankReference, declineReason);
    }

    /** Gives the events once, then forgets them. */
    public List<PaymentEvent> pullEvents() {
        List<PaymentEvent> pulled = List.copyOf(events);
        events.clear();
        return pulled;
    }

    public void authorize(String bankReference) {
        state = state.authorize();
        this.bankReference = bankReference;
        events.add(new PaymentEvent.Authorized(id, bankReference));
    }

    /** To know it before calling the bank. */
    public void checkCanBeAuthorized() {
        state.authorize();
    }

    public void decline(String reason) {
        state = state.decline();
        this.declineReason = reason;
        events.add(new PaymentEvent.Declined(id, reason));
    }

    public void capture() {
        state = state.capture();
        events.add(new PaymentEvent.Captured(id, amount, fee));
    }

    public void cancel() {
        state = state.cancel();
        events.add(new PaymentEvent.Cancelled(id));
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
        events.add(new PaymentEvent.Refunded(id, refund));
    }

    public boolean isKnownByTheBank() {
        return bankReference != null;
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
