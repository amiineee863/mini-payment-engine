package com.minipay.adapter.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.minipay.domain.event.PaymentEvent;

/** Runs after the commit: no receipt for a capture that was rolled back. A log replaces the real email. */
@Component
class ReceiptListener {

    private static final Logger log = LoggerFactory.getLogger(ReceiptListener.class);

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void on(PaymentEvent.Captured event) {
        log.info("Receipt for payment {}: {}", event.paymentId(), event.amount());
    }
}
