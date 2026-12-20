package com.minipay.application;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.minipay.application.port.PaymentRepository;
import com.minipay.domain.payment.Payment;
import com.minipay.domain.payment.PaymentSnapshot;

class InMemoryPayments implements PaymentRepository {

    private final Map<UUID, PaymentSnapshot> rows = new HashMap<>();

    @Override
    public void save(Payment payment) {
        rows.put(payment.id(), payment.snapshot());
    }

    @Override
    public Optional<Payment> find(UUID id) {
        return Optional.ofNullable(rows.get(id)).map(Payment::restore);
    }

    @Override
    public Optional<Payment> findAndLock(UUID id) {
        return find(id);
    }

    int size() {
        return rows.size();
    }
}
