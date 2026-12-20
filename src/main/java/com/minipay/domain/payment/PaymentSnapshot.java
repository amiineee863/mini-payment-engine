package com.minipay.domain.payment;

import java.time.Instant;
import java.util.UUID;

import com.minipay.domain.money.Money;

/** The raw data of a payment, used to save it and rebuild it without opening setters on Payment. */
public record PaymentSnapshot(
        UUID id,
        String customerId,
        String country,
        Money amount,
        PaymentMethod method,
        Money fee,
        Instant createdAt,
        PaymentStatus status,
        Money refunded,
        String bankReference,
        String declineReason) {
}
