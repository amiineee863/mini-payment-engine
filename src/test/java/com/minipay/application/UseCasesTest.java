package com.minipay.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.minipay.application.port.BankAnswer;
import com.minipay.application.port.BankUnavailableException;
import com.minipay.application.port.IdempotencyStore;
import com.minipay.domain.event.PaymentEvent;
import com.minipay.domain.fee.CardFee;
import com.minipay.domain.fee.FeeCalculator;
import com.minipay.domain.fee.TransferFee;
import com.minipay.domain.fee.WalletFee;
import com.minipay.domain.fraud.FraudCheckChain;
import com.minipay.domain.fraud.MaxAmountCheck;
import com.minipay.domain.money.Money;
import com.minipay.domain.payment.InvalidTransitionException;
import com.minipay.domain.payment.Payment;
import com.minipay.domain.payment.PaymentMethod;
import com.minipay.domain.payment.PaymentStatus;

/** The use cases with fakes: no Spring, no database, runs in milliseconds. */
class UseCasesTest {

    private final InMemoryPayments payments = new InMemoryPayments();
    private final FakeBank bank = new FakeBank();
    private final List<PaymentEvent> events = new ArrayList<>();
    private final BankRouter router = new BankRouter(List.of(bank));
    private final IdempotencyGuard guard = new IdempotencyGuard(new InMemoryKeys());

    private final CreatePayment create = new CreatePayment(payments, guard,
            new FeeCalculator(List.of(new CardFee(), new TransferFee(), new WalletFee())), events::addAll,
            Clock.fixed(Instant.parse("2026-12-20T10:00:00Z"), ZoneOffset.UTC));
    private final AuthorizePayment authorize = new AuthorizePayment(payments, router,
            new FraudCheckChain(List.of(new MaxAmountCheck(Money.euros("5000")))), events::addAll);
    private final CapturePayment capture = new CapturePayment(payments, router, events::addAll);
    private final CancelPayment cancel = new CancelPayment(payments, router, events::addAll);
    private final RefundPayment refund = new RefundPayment(payments, router, guard, events::addAll);

    @Test
    void full_life_of_a_payment() {
        UUID id = create("100");
        authorize.handle(id);
        capture.handle(id);
        refund.handle("refund-1", id, Money.euros("40"));

        Payment payment = payments.find(id).orElseThrow();
        assertThat(payment.status()).isEqualTo(PaymentStatus.PARTIALLY_REFUNDED);
        assertThat(payment.fee()).isEqualTo(Money.euros("1.65"));
        assertThat(bank.calls).containsExactly("authorize", "capture", "refund 40.00 EUR");
        assertThat(events).extracting(event -> event.getClass().getSimpleName())
                .containsExactly("Created", "Authorized", "Captured", "Refunded");
    }

    @Test
    void same_key_twice_creates_only_one_payment() {
        Payment first = create.handle("key-1", command("100"));
        Payment second = create.handle("key-1", command("100.00"));

        assertThat(second.id()).isEqualTo(first.id());
        assertThat(payments.size()).isEqualTo(1);
        assertThat(events).hasSize(1);
    }

    @Test
    void same_key_with_another_amount_is_an_error() {
        create.handle("key-1", command("100"));
        assertThatThrownBy(() -> create.handle("key-1", command("200")))
                .isInstanceOf(IdempotencyConflictException.class);
    }

    @Test
    void same_refund_sent_twice_gives_the_money_back_once() {
        UUID id = capturedPayment("100");
        refund.handle("refund-1", id, Money.euros("40"));
        refund.handle("refund-1", id, Money.euros("40"));

        assertThat(payments.find(id).orElseThrow().refunded()).isEqualTo(Money.euros("40"));
        assertThat(bank.calls).containsOnlyOnce("refund 40.00 EUR");
    }

    @Test
    void fraud_declines_without_calling_the_bank() {
        UUID id = create("6000");
        authorize.handle(id);

        assertThat(payments.find(id).orElseThrow().status()).isEqualTo(PaymentStatus.DECLINED);
        assertThat(bank.calls).isEmpty();
    }

    @Test
    void bank_can_refuse() {
        bank.answer = new BankAnswer.Refused("insufficient funds");
        UUID id = create("100");
        authorize.handle(id);

        assertThat(payments.find(id).orElseThrow().declineReason()).isEqualTo("insufficient funds");
    }

    @Test
    void bank_is_never_called_for_a_forbidden_action() {
        UUID id = create("100");

        assertThatThrownBy(() -> capture.handle(id)).isInstanceOf(InvalidTransitionException.class);
        cancel.handle(id);
        assertThatThrownBy(() -> authorize.handle(id)).isInstanceOf(InvalidTransitionException.class);
        assertThat(bank.calls).isEmpty();
    }

    @Test
    void cancelling_an_authorized_payment_releases_the_money_at_the_bank() {
        UUID id = create("100");
        authorize.handle(id);
        cancel.handle(id);
        assertThat(bank.calls).containsExactly("authorize", "cancel");
    }

    @Test
    void when_the_bank_is_down_nothing_changes_and_we_can_retry() {
        UUID id = create("100");
        bank.down = true;
        assertThatThrownBy(() -> authorize.handle(id)).isInstanceOf(BankUnavailableException.class);
        assertThat(payments.find(id).orElseThrow().status()).isEqualTo(PaymentStatus.CREATED);

        bank.down = false;
        authorize.handle(id);
        assertThat(payments.find(id).orElseThrow().status()).isEqualTo(PaymentStatus.AUTHORIZED);
    }

    @Test
    void unknown_payment() {
        assertThatThrownBy(() -> capture.handle(UUID.randomUUID())).isInstanceOf(PaymentNotFoundException.class);
    }

    private UUID create(String amount) {
        return create.handle(UUID.randomUUID().toString(), command(amount)).id();
    }

    private UUID capturedPayment(String amount) {
        UUID id = create(amount);
        authorize.handle(id);
        capture.handle(id);
        return id;
    }

    private static CreatePayment.Command command(String amount) {
        return new CreatePayment.Command("client-1", "FR", Money.euros(amount), PaymentMethod.CARD);
    }

    private static class InMemoryKeys implements IdempotencyStore {
        private final Map<String, StoredRequest> rows = new HashMap<>();

        @Override
        public boolean reserve(String key, String request, UUID paymentId) {
            return rows.putIfAbsent(key, new StoredRequest(request, paymentId)) == null;
        }

        @Override
        public Optional<StoredRequest> find(String key) {
            return Optional.ofNullable(rows.get(key));
        }
    }
}
