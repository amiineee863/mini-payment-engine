package com.minipay.config;

import java.time.Clock;
import java.util.List;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.minipay.domain.fee.CardFee;
import com.minipay.domain.fee.FeeCalculator;
import com.minipay.domain.fee.TransferFee;
import com.minipay.domain.fee.WalletFee;
import com.minipay.domain.fraud.BlockedCountryCheck;
import com.minipay.domain.fraud.FraudCheckChain;
import com.minipay.domain.fraud.MaxAmountCheck;
import com.minipay.domain.fraud.PaymentCounter;
import com.minipay.domain.fraud.TooManyPaymentsCheck;
import com.minipay.domain.money.Money;

/** The domain has no Spring annotations, so its objects are created here. */
@Configuration
@EnableConfigurationProperties(FraudProperties.class)
public class DomainConfig {

    @Bean
    FeeCalculator feeCalculator() {
        return new FeeCalculator(List.of(new CardFee(), new TransferFee(), new WalletFee()));
    }

    @Bean
    FraudCheckChain fraudCheckChain(FraudProperties fraud, PaymentCounter counter) {
        // cheapest first, the one that needs the database last
        return new FraudCheckChain(List.of(
                new MaxAmountCheck(Money.euros(fraud.maxAmount().toPlainString())),
                new BlockedCountryCheck(fraud.blockedCountries()),
                new TooManyPaymentsCheck(counter, fraud.maxPayments(), fraud.window())));
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
