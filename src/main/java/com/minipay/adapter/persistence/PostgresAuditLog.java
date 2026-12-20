package com.minipay.adapter.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.minipay.application.port.AuditLog;

@Repository
class PostgresAuditLog implements AuditLog {

    private final JdbcClient jdbc;

    PostgresAuditLog(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void add(UUID paymentId, String action, String detail) {
        jdbc.sql("insert into audit_log (payment_id, action, detail) values (:paymentId, :action, :detail)")
                .param("paymentId", paymentId)
                .param("action", action)
                .param("detail", detail)
                .update();
    }

    @Override
    public List<Entry> historyOf(UUID paymentId) {
        return jdbc.sql("select action, detail, at from audit_log where payment_id = :paymentId order by id")
                .param("paymentId", paymentId)
                .query((row, n) -> new Entry(row.getString("action"), row.getString("detail"),
                        row.getTimestamp("at").toInstant()))
                .list();
    }
}
