package com.minipay.adapter.web;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.minipay.application.AuthorizePayment;
import com.minipay.application.CancelPayment;
import com.minipay.application.CapturePayment;
import com.minipay.application.CreatePayment;
import com.minipay.application.ReadPayment;
import com.minipay.application.RefundPayment;
import com.minipay.application.port.AuditLog;
import com.minipay.domain.money.Money;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/payments")
class PaymentController {

    private static final String KEY = "Idempotency-Key";

    private final CreatePayment create;
    private final AuthorizePayment authorize;
    private final CapturePayment capture;
    private final CancelPayment cancel;
    private final RefundPayment refund;
    private final ReadPayment read;

    PaymentController(CreatePayment create, AuthorizePayment authorize, CapturePayment capture,
                      CancelPayment cancel, RefundPayment refund, ReadPayment read) {
        this.create = create;
        this.authorize = authorize;
        this.capture = capture;
        this.cancel = cancel;
        this.refund = refund;
        this.read = read;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PaymentResponse create(@RequestHeader(KEY) @NotBlank @Size(max = 100) String key,
                           @Valid @RequestBody CreatePaymentRequest request) {
        var command = new CreatePayment.Command(
                request.customerId(), request.country(), euros(request.amount()), request.method());
        return PaymentResponse.from(create.handle(key, command));
    }

    @PostMapping("/{id}/authorize")
    PaymentResponse authorize(@PathVariable UUID id) {
        return PaymentResponse.from(authorize.handle(id));
    }

    @PostMapping("/{id}/capture")
    PaymentResponse capture(@PathVariable UUID id) {
        return PaymentResponse.from(capture.handle(id));
    }

    @PostMapping("/{id}/cancel")
    PaymentResponse cancel(@PathVariable UUID id) {
        return PaymentResponse.from(cancel.handle(id));
    }

    @PostMapping("/{id}/refunds")
    PaymentResponse refund(@PathVariable UUID id,
                           @RequestHeader(KEY) @NotBlank @Size(max = 100) String key,
                           @Valid @RequestBody RefundRequest request) {
        return PaymentResponse.from(refund.handle(key, id, euros(request.amount())));
    }

    @GetMapping("/{id}")
    PaymentResponse read(@PathVariable UUID id) {
        return PaymentResponse.from(read.byId(id));
    }

    @GetMapping("/{id}/history")
    List<AuditLog.Entry> history(@PathVariable UUID id) {
        return read.history(id);
    }

    private static Money euros(BigDecimal amount) {
        return Money.euros(amount.toPlainString());
    }
}
