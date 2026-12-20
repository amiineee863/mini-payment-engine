package com.minipay.application.port;

import java.util.Optional;
import java.util.UUID;

public interface IdempotencyStore {

    /** @return false if the key was already used */
    boolean reserve(String key, String request, UUID paymentId);

    Optional<StoredRequest> find(String key);

    record StoredRequest(String request, UUID paymentId) {}
}
