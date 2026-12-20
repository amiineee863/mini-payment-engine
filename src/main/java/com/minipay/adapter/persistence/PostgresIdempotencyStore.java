package com.minipay.adapter.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.minipay.application.port.IdempotencyStore;

@Repository
class PostgresIdempotencyStore implements IdempotencyStore {

    private final JdbcClient jdbc;

    PostgresIdempotencyStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * If another transaction is inserting the same key, postgres makes us wait until it ends:
     * it committed = 0 rows for us, it rolled back = the key is ours.
     * A "select then insert" would let both requests through.
     */
    @Override
    public boolean reserve(String key, String request, UUID paymentId) {
        return jdbc.sql("""
                        insert into idempotency_key (key, request, payment_id)
                        values (:key, :request, :paymentId)
                        on conflict (key) do nothing
                        """)
                .param("key", key)
                .param("request", request)
                .param("paymentId", paymentId)
                .update() == 1;
    }

    @Override
    public Optional<StoredRequest> find(String key) {
        return jdbc.sql("select request, payment_id from idempotency_key where key = :key")
                .param("key", key)
                .query((row, n) -> new StoredRequest(row.getString("request"), row.getObject("payment_id", UUID.class)))
                .optional();
    }
}
