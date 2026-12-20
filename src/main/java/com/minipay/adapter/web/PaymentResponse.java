package com.minipay.adapter.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.minipay.domain.payment.Payment;
import com.minipay.domain.payment.PaymentMethod;
import com.minipay.domain.payment.PaymentStatus;

record PaymentResponse(
        UUID id,
        String customerId,
        BigDecimal amount,
        String currency,
        PaymentMethod method,
        BigDecimal fee,
        PaymentStatus status,
        BigDecimal refunded,
        String declineReason,
        Instant createdAt) {

    static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.id(),
                payment.customerId(),
                payment.amount().amount(),
                payment.amount().currency().getCurrencyCode(),
                payment.method(),
                payment.fee().amount(),
                payment.status(),
                payment.refunded().amount(),
                payment.declineReason(),
                payment.createdAt());
    }
}
