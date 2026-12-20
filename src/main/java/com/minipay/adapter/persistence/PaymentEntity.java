package com.minipay.adapter.persistence;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.UUID;

import com.minipay.domain.money.Money;
import com.minipay.domain.payment.PaymentMethod;
import com.minipay.domain.payment.PaymentSnapshot;
import com.minipay.domain.payment.PaymentStatus;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Only for the database. The rules are in the domain Payment, which knows nothing about JPA. */
@Entity
@Table(name = "payment")
class PaymentEntity {

    @Id
    private UUID id;
    private String customerId;
    private String country;
    private BigDecimal amount;
    private String currency;
    @Enumerated(EnumType.STRING)
    private PaymentMethod method;
    private BigDecimal fee;
    private Instant createdAt;
    @Enumerated(EnumType.STRING)
    private PaymentStatus status;
    private BigDecimal refunded;
    private String bankReference;
    private String declineReason;

    protected PaymentEntity() {
    }

    static PaymentEntity from(PaymentSnapshot s) {
        PaymentEntity entity = new PaymentEntity();
        entity.id = s.id();
        entity.customerId = s.customerId();
        entity.country = s.country();
        entity.amount = s.amount().amount();
        entity.currency = s.amount().currency().getCurrencyCode();
        entity.method = s.method();
        entity.fee = s.fee().amount();
        entity.createdAt = s.createdAt();
        entity.status = s.status();
        entity.refunded = s.refunded().amount();
        entity.bankReference = s.bankReference();
        entity.declineReason = s.declineReason();
        return entity;
    }

    PaymentSnapshot toSnapshot() {
        return new PaymentSnapshot(id, customerId, country, money(amount), method, money(fee), createdAt, status,
                money(refunded), bankReference, declineReason);
    }

    private Money money(BigDecimal value) {
        return new Money(value, Currency.getInstance(currency));
    }
}
