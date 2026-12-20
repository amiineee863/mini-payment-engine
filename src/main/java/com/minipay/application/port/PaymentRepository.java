package com.minipay.application.port;

import java.util.Optional;
import java.util.UUID;

import com.minipay.domain.payment.Payment;

public interface PaymentRepository {

    void save(Payment payment);

    Optional<Payment> find(UUID id);

    /** Same as find, but a second request on the same payment waits for the first one to finish. */
    Optional<Payment> findAndLock(UUID id);
}
