package com.minipay.domain.payment;

/**
 * State pattern. Everything is forbidden by default, each state only overrides what it allows
 * and returns the next state.
 */
sealed interface PaymentState {

    PaymentStatus status();

    default PaymentState authorize() {
        throw new InvalidTransitionException(status(), "authorize");
    }

    default PaymentState decline() {
        throw new InvalidTransitionException(status(), "decline");
    }

    default PaymentState capture() {
        throw new InvalidTransitionException(status(), "capture");
    }

    default PaymentState cancel() {
        throw new InvalidTransitionException(status(), "cancel");
    }

    default PaymentState refund(boolean nothingLeft) {
        throw new InvalidTransitionException(status(), "refund");
    }

    static PaymentState of(PaymentStatus status) {
        return switch (status) {
            case CREATED -> new Created();
            case AUTHORIZED -> new Authorized();
            case CAPTURED -> new Captured();
            case PARTIALLY_REFUNDED -> new PartiallyRefunded();
            case DECLINED -> new Declined();
            case REFUNDED -> new Refunded();
            case CANCELLED -> new Cancelled();
        };
    }

    record Created() implements PaymentState {
        public PaymentStatus status() { return PaymentStatus.CREATED; }

        public PaymentState authorize() { return new Authorized(); }

        public PaymentState decline() { return new Declined(); }

        public PaymentState cancel() { return new Cancelled(); }
    }

    record Authorized() implements PaymentState {
        public PaymentStatus status() { return PaymentStatus.AUTHORIZED; }

        public PaymentState capture() { return new Captured(); }

        public PaymentState cancel() { return new Cancelled(); }
    }

    record Captured() implements PaymentState {
        public PaymentStatus status() { return PaymentStatus.CAPTURED; }

        public PaymentState refund(boolean nothingLeft) {
            return nothingLeft ? new Refunded() : new PartiallyRefunded();
        }
    }

    record PartiallyRefunded() implements PaymentState {
        public PaymentStatus status() { return PaymentStatus.PARTIALLY_REFUNDED; }

        public PaymentState refund(boolean nothingLeft) {
            return nothingLeft ? new Refunded() : this;
        }
    }

    // final states: nothing is allowed anymore

    record Declined() implements PaymentState {
        public PaymentStatus status() { return PaymentStatus.DECLINED; }
    }

    record Refunded() implements PaymentState {
        public PaymentStatus status() { return PaymentStatus.REFUNDED; }
    }

    record Cancelled() implements PaymentState {
        public PaymentStatus status() { return PaymentStatus.CANCELLED; }
    }
}
