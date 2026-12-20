package com.minipay.domain.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.minipay.domain.money.Money;

class PaymentTest {

    @Test
    void a_new_payment_is_created() {
        assertThat(newPayment().status()).isEqualTo(PaymentStatus.CREATED);
    }

    @Test
    void an_authorized_payment_can_be_captured() {
        Payment payment = authorizedPayment();
        payment.capture();
        assertThat(payment.status()).isEqualTo(PaymentStatus.CAPTURED);
    }

    @Test
    void a_payment_cannot_be_captured_before_authorization() {
        assertThatThrownBy(() -> newPayment().capture()).isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void a_payment_cannot_be_captured_twice() {
        Payment payment = capturedPayment();
        assertThatThrownBy(payment::capture).isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void a_refunded_payment_cannot_be_captured() {
        Payment payment = capturedPayment();
        payment.refund(Money.euros("100"));
        assertThat(payment.status()).isEqualTo(PaymentStatus.REFUNDED);
        assertThatThrownBy(payment::capture).isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void a_payment_can_be_cancelled_until_it_is_captured() {
        Payment created = newPayment();
        created.cancel();
        Payment authorized = authorizedPayment();
        authorized.cancel();

        assertThat(created.status()).isEqualTo(PaymentStatus.CANCELLED);
        assertThat(authorized.status()).isEqualTo(PaymentStatus.CANCELLED);
        assertThatThrownBy(() -> capturedPayment().cancel()).isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void a_declined_payment_is_final() {
        Payment payment = newPayment();
        payment.decline("insufficient funds");

        assertThat(payment.status()).isEqualTo(PaymentStatus.DECLINED);
        assertThat(payment.declineReason()).isEqualTo("insufficient funds");
        assertThatThrownBy(() -> payment.authorize("REF")).isInstanceOf(InvalidTransitionException.class);
        assertThatThrownBy(payment::cancel).isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void only_euros_are_accepted() {
        assertThatThrownBy(() -> Payment.create(UUID.randomUUID(), "client-1", "FR", Money.of("10", "USD"),
                PaymentMethod.CARD, Money.euros("0"), Instant.now())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void a_payment_of_zero_makes_no_sense() {
        assertThatThrownBy(() -> Payment.create(UUID.randomUUID(), "client-1", "FR", Money.euros("0"),
                PaymentMethod.CARD, Money.euros("0"), Instant.now())).isInstanceOf(IllegalArgumentException.class);
    }

    private static Payment newPayment() {
        return Payment.create(UUID.randomUUID(), "client-1", "FR", Money.euros("100"),
                PaymentMethod.CARD, Money.euros("1.65"), Instant.parse("2026-12-20T10:00:00Z"));
    }

    private static Payment authorizedPayment() {
        Payment payment = newPayment();
        payment.authorize("BANK-REF");
        return payment;
    }

    private static Payment capturedPayment() {
        Payment payment = authorizedPayment();
        payment.capture();
        return payment;
    }
}
