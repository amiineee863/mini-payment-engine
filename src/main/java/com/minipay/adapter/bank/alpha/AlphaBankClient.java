package com.minipay.adapter.bank.alpha;

import java.util.UUID;

import org.springframework.stereotype.Component;

/**
 * Fake bank. Pretend this is a library we cannot modify: amounts in cents, answers with numeric codes.
 * Like a real test environment, some amounts trigger an error: x.51 = no money, x.91 = bank down.
 */
@Component
public class AlphaBankClient {

    public record Response(String code, String transactionId) {}

    public Response debit(String orderNumber, long cents) {
        return switch ((int) (cents % 100)) {
            case 51 -> new Response("51", null);
            case 91 -> new Response("91", null);
            default -> new Response("00", "ALPHA-" + UUID.randomUUID());
        };
    }

    public Response settle(String transactionId) {
        return new Response("00", transactionId);
    }

    public Response reverse(String transactionId) {
        return new Response("00", transactionId);
    }

    public Response credit(String transactionId, long cents) {
        return new Response("00", transactionId);
    }
}
