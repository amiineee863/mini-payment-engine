package com.minipay.application;

public class IdempotencyConflictException extends RuntimeException {

    public IdempotencyConflictException(String key) {
        super("The key " + key + " was already used for a different request");
    }
}
