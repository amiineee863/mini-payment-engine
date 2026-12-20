package com.minipay.application.port;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AuditLog {

    void add(UUID paymentId, String action, String detail);

    List<Entry> historyOf(UUID paymentId);

    record Entry(String action, String detail, Instant at) {}
}
