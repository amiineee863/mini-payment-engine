package com.minipay.domain.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void same_amount_is_equal_even_if_written_differently() {
        assertThat(Money.euros("10")).isEqualTo(Money.euros("10.00"));
    }

    @Test
    void does_not_have_the_double_rounding_problem() {
        // 0.1 + 0.2 with doubles gives 0.30000000000000004
        assertThat(Money.euros("0.10").plus(Money.euros("0.20"))).isEqualTo(Money.euros("0.30"));
    }

    @Test
    void refuses_more_decimals_than_the_currency_allows() {
        assertThatThrownBy(() -> Money.euros("10.005")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Money.of("10.5", "JPY")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refuses_negative_amounts() {
        assertThatThrownBy(() -> Money.euros("-1")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Money.euros("5").minus(Money.euros("6")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refuses_to_mix_currencies() {
        assertThatThrownBy(() -> Money.euros("5").plus(Money.of("5", "USD")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("USD");
    }

    @Test
    void rounds_a_percentage_to_the_nearest_cent() {
        assertThat(Money.euros("19.99").percent(new BigDecimal("1.4"))).isEqualTo(Money.euros("0.28"));
    }

    @Test
    void compares_amounts() {
        assertThat(Money.euros("5").isGreaterThan(Money.euros("4.99"))).isTrue();
        assertThat(Money.euros("5").isGreaterThan(Money.euros("5"))).isFalse();
    }
}
