package com.minipay.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.jayway.jsonpath.JsonPath;

/** Starts the whole application on a real PostgreSQL (one container for all the tests). */
@SpringBootTest
@AutoConfigureMockMvc
abstract class ApiTestBase {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    static {
        POSTGRES.start();
    }

    @Autowired
    MockMvc mvc;

    ResultActions create(String key, String customer, String amount, String method) throws Exception {
        return mvc.perform(post("/api/payments")
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"customerId": "%s", "country": "FR", "amount": %s, "method": "%s"}
                        """.formatted(customer, amount, method)));
    }

    String createdId(String amount, String method) throws Exception {
        return idOf(create(randomText(), randomText(), amount, method));
    }

    String capturedId(String amount) throws Exception {
        String id = createdId(amount, "CARD");
        action(id, "authorize");
        action(id, "capture");
        return id;
    }

    ResultActions action(String id, String action) throws Exception {
        return mvc.perform(post("/api/payments/{id}/{action}", id, action));
    }

    ResultActions refund(String key, String id, String amount) throws Exception {
        return mvc.perform(post("/api/payments/{id}/refunds", id)
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\": " + amount + "}"));
    }

    ResultActions read(String path, String id) throws Exception {
        return mvc.perform(get("/api/payments/{id}" + path, id));
    }

    static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    static String randomText() {
        return UUID.randomUUID().toString();
    }
}
