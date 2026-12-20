package com.minipay.domain.fraud;

import java.time.Instant;

/** What the domain needs to know about past payments. The database part is in an adapter. */
@FunctionalInterface
public interface PaymentCounter {

    long countCreatedBetween(String customerId, Instant from, Instant to);
}
