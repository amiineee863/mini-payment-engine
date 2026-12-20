package com.minipay.adapter.web;

import java.math.BigDecimal;

import com.minipay.domain.payment.PaymentMethod;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

record CreatePaymentRequest(
        @NotBlank @Size(max = 50) String customerId,
        @NotNull @Pattern(regexp = "[A-Z]{2}", message = "must be a 2 letter code, like FR") String country,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @NotNull PaymentMethod method) {
}
