package com.minipay.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

/** The bugs you never see when testing by hand. */
class ConcurrencyTest extends ApiTestBase {

    private static final int REQUESTS = 8;

    @Test
    void same_key_sent_at_the_same_time_creates_one_payment() throws Exception {
        String key = randomText();
        String customer = randomText();
        List<String> ids = allAtOnce(() -> idOf(create(key, customer, "10", "CARD")));
        assertThat(ids).hasSize(REQUESTS).containsOnly(ids.getFirst());
    }

    @Test
    void only_one_capture_wins() throws Exception {
        String id = createdId("10", "CARD");
        action(id, "authorize");

        List<Integer> answers = allAtOnce(() -> action(id, "capture").andReturn().getResponse().getStatus());

        assertThat(answers).containsOnlyOnce(200);
        assertThat(answers).filteredOn(status -> status == 409).hasSize(REQUESTS - 1);
        read("/history", id).andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void never_refunds_more_than_the_payment() throws Exception {
        String id = capturedId("100");

        List<Integer> answers =
                allAtOnce(() -> refund(randomText(), id, "30").andReturn().getResponse().getStatus());

        assertThat(answers).filteredOn(status -> status == 200).hasSize(3);
        read("", id).andExpect(jsonPath("$.refunded").value(90.0));
    }

    private static <R> List<R> allAtOnce(Callable<R> request) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService threads = Executors.newFixedThreadPool(REQUESTS)) {
            List<Future<R>> futures = new ArrayList<>();
            for (int i = 0; i < REQUESTS; i++) {
                futures.add(threads.submit(() -> {
                    start.await();
                    return request.call();
                }));
            }
            start.countDown();
            List<R> results = new ArrayList<>();
            for (Future<R> future : futures) {
                results.add(future.get());
            }
            return results;
        }
    }
}
