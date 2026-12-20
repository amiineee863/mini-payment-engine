package com.minipay.config;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("minipay.fraud")
public record FraudProperties(
        BigDecimal maxAmount,
        Set<String> blockedCountries,
        int maxPayments,
        Duration window) {
}
