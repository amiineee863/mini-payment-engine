package com.minipay.application;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.minipay.application.port.IdempotencyStore;
import com.minipay.application.port.IdempotencyStore.StoredRequest;

/**
 * A client that got a timeout does not know if its request worked, so it sends it again.
 * With the same key we must not create or refund a second time.
 */
@Component
public class IdempotencyGuard {

    private final IdempotencyStore store;

    public IdempotencyGuard(IdempotencyStore store) {
        this.store = store;
    }

    /** @return the payment of the first request if the key was already used, empty if this is the first time */
    public Optional<UUID> findPrevious(String key, String request, UUID paymentId) {
        if (store.reserve(key, request, paymentId)) {
            return Optional.empty();
        }
        StoredRequest previous = store.find(key).orElseThrow();
        if (!previous.request().equals(request)) {
            throw new IdempotencyConflictException(key);
        }
        return Optional.of(previous.paymentId());
    }
}
