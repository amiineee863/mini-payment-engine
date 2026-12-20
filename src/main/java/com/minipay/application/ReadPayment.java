package com.minipay.application;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.minipay.application.port.AuditLog;
import com.minipay.application.port.PaymentRepository;
import com.minipay.domain.payment.Payment;

@Service
@Transactional(readOnly = true)
public class ReadPayment {

    private final PaymentRepository payments;
    private final AuditLog audit;

    public ReadPayment(PaymentRepository payments, AuditLog audit) {
        this.payments = payments;
        this.audit = audit;
    }

    public Payment byId(UUID id) {
        return payments.find(id).orElseThrow(() -> new PaymentNotFoundException(id));
    }

    public List<AuditLog.Entry> history(UUID id) {
        byId(id);
        return audit.historyOf(id);
    }
}
