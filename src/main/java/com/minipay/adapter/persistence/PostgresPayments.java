package com.minipay.adapter.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import com.minipay.application.port.PaymentRepository;
import com.minipay.domain.fraud.PaymentCounter;
import com.minipay.domain.payment.Payment;

@Repository
class PostgresPayments implements PaymentRepository, PaymentCounter {

    private final PaymentJpaRepository jpa;

    PostgresPayments(PaymentJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void save(Payment payment) {
        // flush now: the audit log (plain SQL) has a foreign key to this row
        jpa.saveAndFlush(PaymentEntity.from(payment.snapshot()));
    }

    @Override
    public Optional<Payment> find(UUID id) {
        return jpa.findById(id).map(entity -> Payment.restore(entity.toSnapshot()));
    }

    @Override
    public Optional<Payment> findAndLock(UUID id) {
        return jpa.findAndLock(id).map(entity -> Payment.restore(entity.toSnapshot()));
    }

    @Override
    public long countCreatedBetween(String customerId, Instant from, Instant to) {
        return jpa.countByCustomerIdAndCreatedAtBetween(customerId, from, to);
    }
}
