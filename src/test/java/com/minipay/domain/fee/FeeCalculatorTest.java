package com.minipay.domain.fee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.minipay.domain.money.Money;
import com.minipay.domain.payment.PaymentMethod;

class FeeCalculatorTest {

    private final FeeCalculator calculator =
            new FeeCalculator(List.of(new CardFee(), new TransferFee(), new WalletFee()));

    @ParameterizedTest
    @CsvSource({
            "CARD,     100.00, 1.65",  // 1.4% + 0.25
            "CARD,     19.99,  0.53",
            "TRANSFER, 100.00, 0.30",  // fixed
            "TRANSFER, 900.00, 0.30",
            "WALLET,   100.00, 2.90",  // 2.9%, 20 max
            "WALLET,   900.00, 20.00",
    })
    void each_method_has_its_own_fee(PaymentMethod method, String amount, String expected) {
        assertThat(calculator.feeFor(method, Money.euros(amount))).isEqualTo(Money.euros(expected));
    }

    @Test
    void the_fee_is_never_higher_than_the_payment() {
        assertThat(calculator.feeFor(PaymentMethod.CARD, Money.euros("0.10"))).isEqualTo(Money.euros("0.10"));
    }

    @Test
    void fails_at_startup_if_a_method_has_no_fee() {
        List<FeePolicy> walletIsMissing = List.of(new CardFee(), new TransferFee());
        assertThatThrownBy(() -> new FeeCalculator(walletIsMissing))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("WALLET");
    }
}
