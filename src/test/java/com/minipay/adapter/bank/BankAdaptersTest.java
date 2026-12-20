package com.minipay.adapter.bank;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.minipay.adapter.bank.alpha.AlphaBankAdapter;
import com.minipay.adapter.bank.alpha.AlphaBankClient;
import com.minipay.adapter.bank.beta.BetaBankAdapter;
import com.minipay.adapter.bank.beta.BetaBankClient;
import com.minipay.application.port.BankAnswer;
import com.minipay.application.port.BankGateway;
import com.minipay.application.port.BankUnavailableException;
import com.minipay.domain.money.Money;
import com.minipay.domain.payment.Payment;
import com.minipay.domain.payment.PaymentMethod;

/** Both banks have to pass the same tests: for the rest of the code they are interchangeable (Liskov). */
class BankAdaptersTest {

    static Stream<BankGateway> banks() {
        return Stream.of(new AlphaBankAdapter(new AlphaBankClient()), new BetaBankAdapter(new BetaBankClient()));
    }

    @ParameterizedTest
    @MethodSource("banks")
    void approves_and_gives_a_reference(BankGateway bank) {
        assertThat(bank.authorize(payment("12.50")))
                .isInstanceOfSatisfying(BankAnswer.Approved.class, ok -> assertThat(ok.reference()).isNotBlank());
    }

    @ParameterizedTest
    @MethodSource("banks")
    void translates_a_refusal(BankGateway bank) {
        assertThat(bank.authorize(payment("10.51"))).isEqualTo(new BankAnswer.Refused("insufficient funds"));
    }

    @ParameterizedTest
    @MethodSource("banks")
    void translates_an_outage(BankGateway bank) {
        assertThatThrownBy(() -> bank.authorize(payment("10.91"))).isInstanceOf(BankUnavailableException.class);
    }

    @ParameterizedTest
    @MethodSource("banks")
    void accepts_the_operations_after_the_authorization(BankGateway bank) {
        Payment payment = payment("12.50");
        payment.authorize(((BankAnswer.Approved) bank.authorize(payment)).reference());

        assertThatCode(() -> {
            bank.capture(payment);
            bank.refund(payment, Money.euros("2.50"));
            bank.cancel(payment);
        }).doesNotThrowAnyException();
    }

    @Test
    void cards_go_to_alpha_and_the_rest_to_beta() {
        BankGateway alpha = new AlphaBankAdapter(new AlphaBankClient());
        BankGateway beta = new BetaBankAdapter(new BetaBankClient());
        for (PaymentMethod method : PaymentMethod.values()) {
            assertThat(alpha.supports(method)).isEqualTo(method == PaymentMethod.CARD);
            assertThat(beta.supports(method)).isEqualTo(method != PaymentMethod.CARD);
        }
    }

    private static Payment payment(String amount) {
        return Payment.create(UUID.randomUUID(), "client-1", "FR", Money.euros(amount),
                PaymentMethod.CARD, Money.euros("0"), Instant.now());
    }
}
