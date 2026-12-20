package com.minipay.domain.payment;

public class InvalidTransitionException extends RuntimeException {

    public InvalidTransitionException(PaymentStatus from, String action) {
        super("Cannot " + action + " a payment that is " + from);
    }
}
