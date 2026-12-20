package com.minipay.domain.event;

import java.util.UUID;

import com.minipay.domain.money.Money;

/** Something that happened to a payment. Sealed, so a switch on events has to handle all of them. */
public sealed interface PaymentEvent {

    UUID paymentId();

    record Created(UUID paymentId) implements PaymentEvent {}

    record Authorized(UUID paymentId, String bankReference) implements PaymentEvent {}

    record Declined(UUID paymentId, String reason) implements PaymentEvent {}

    record Captured(UUID paymentId, Money amount, Money fee) implements PaymentEvent {}

    record Cancelled(UUID paymentId) implements PaymentEvent {}

    record Refunded(UUID paymentId, Money amount) implements PaymentEvent {}
}
