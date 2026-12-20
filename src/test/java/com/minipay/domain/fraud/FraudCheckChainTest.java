package com.minipay.domain.fraud;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.minipay.domain.money.Money;
import com.minipay.domain.payment.Payment;
import com.minipay.domain.payment.PaymentMethod;

class FraudCheckChainTest {

    private static final FraudCheck MAX_AMOUNT = new MaxAmountCheck(Money.euros("5000"));
    private static final FraudCheck BLOCKED_COUNTRY = new BlockedCountryCheck(Set.of("XX"));

    @Test
    void a_normal_payment_goes_through() {
        var chain = new FraudCheckChain(List.of(MAX_AMOUNT, BLOCKED_COUNTRY, tooMany(3)));
        assertThat(chain.findProblem(payment("5000", "FR"))).isEmpty();
    }

    @Test
    void refuses_an_amount_over_the_limit() {
        assertThat(MAX_AMOUNT.findProblem(payment("5000.01", "FR"))).isPresent();
    }

    @Test
    void refuses_a_blocked_country() {
        assertThat(BLOCKED_COUNTRY.findProblem(payment("10", "XX"))).isPresent();
    }

    @Test
    void refuses_too_many_payments_in_a_short_time() {
        assertThat(tooMany(3).findProblem(payment("10", "FR"))).isEmpty();
        assertThat(tooMany(4).findProblem(payment("10", "FR"))).isPresent();
    }

    @Test
    void looks_only_at_the_last_minute_of_this_customer() {
        Payment payment = payment("10", "FR");
        new TooManyPaymentsCheck((customer, from, to) -> {
            assertThat(customer).isEqualTo("client-1");
            assertThat(from).isEqualTo(payment.createdAt().minusSeconds(60));
            assertThat(to).isEqualTo(payment.createdAt());
            return 1;
        }, 3, Duration.ofMinutes(1)).findProblem(payment);
    }

    @Test
    void stops_at_the_first_problem() {
        AtomicInteger databaseCalls = new AtomicInteger();
        FraudCheck expensive = new TooManyPaymentsCheck(
                (customer, from, to) -> databaseCalls.incrementAndGet(), 3, Duration.ofMinutes(1));

        var chain = new FraudCheckChain(List.of(MAX_AMOUNT, expensive));

        assertThat(chain.findProblem(payment("9999", "FR"))).hasValueSatisfying(
                problem -> assertThat(problem).contains("5000.00 EUR"));
        assertThat(databaseCalls).hasValue(0);
    }

    private static FraudCheck tooMany(int alreadyDone) {
        return new TooManyPaymentsCheck((customer, from, to) -> alreadyDone, 3, Duration.ofMinutes(1));
    }

    private static Payment payment(String amount, String country) {
        return Payment.create(UUID.randomUUID(), "client-1", country, Money.euros(amount),
                PaymentMethod.CARD, Money.euros("0"), Instant.parse("2026-12-20T10:00:00Z"));
    }
}
