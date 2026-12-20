package com.minipay.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class PaymentApiTest extends ApiTestBase {

    @Test
    void from_creation_to_refund(CapturedOutput output) throws Exception {
        String id = createdId("100", "CARD");

        action(id, "authorize").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("AUTHORIZED"));
        assertThat(output).doesNotContain("Receipt for payment " + id);
        action(id, "capture").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CAPTURED"));
        assertThat(output).contains("Receipt for payment " + id);
        refund(randomText(), id, "40").andExpect(status().isOk());

        read("", id)
                .andExpect(jsonPath("$.status").value("PARTIALLY_REFUNDED"))
                .andExpect(jsonPath("$.fee").value(1.65))
                .andExpect(jsonPath("$.refunded").value(40.0));
        read("/history", id)
                .andExpect(jsonPath("$[*].action").value(contains("CREATED", "AUTHORIZED", "CAPTURED", "REFUNDED")));
    }

    @Test
    void forbidden_transition_gives_409() throws Exception {
        String id = createdId("100", "CARD");
        action(id, "capture")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("CREATED")));
    }

    @Test
    void refund_too_big_gives_422() throws Exception {
        refund(randomText(), capturedId("100"), "100.01").andExpect(status().is(422));
    }

    @Test
    void bank_refusal_is_a_normal_answer_not_an_error() throws Exception {
        String id = createdId("10.51", "WALLET");
        action(id, "authorize")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.declineReason").value("insufficient funds"));
    }

    @Test
    void bank_down_gives_503_and_changes_nothing() throws Exception {
        String id = createdId("10.91", "TRANSFER");
        action(id, "authorize").andExpect(status().isServiceUnavailable());

        read("", id).andExpect(jsonPath("$.status").value("CREATED"));
        read("/history", id).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void fourth_payment_in_a_minute_is_declined() throws Exception {
        String customer = randomText();
        for (int i = 0; i < 3; i++) {
            String id = idOf(create(randomText(), customer, "10", "CARD"));
            action(id, "authorize").andExpect(jsonPath("$.status").value("AUTHORIZED"));
        }
        String fourth = idOf(create(randomText(), customer, "10", "CARD"));
        action(fourth, "authorize")
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.declineReason").value(containsString("more than 3 payments")));
    }

    @Test
    void same_key_gives_back_the_same_payment() throws Exception {
        String key = randomText();
        String first = idOf(create(key, "client-1", "10", "CARD").andExpect(status().isCreated()));
        String second = idOf(create(key, "client-1", "10", "CARD").andExpect(status().isCreated()));
        assertThat(second).isEqualTo(first);

        create(key, "client-1", "99", "CARD").andExpect(status().is(422));
    }

    @Test
    void bad_requests_give_400() throws Exception {
        create(randomText(), "client-1", "-5", "CARD").andExpect(status().isBadRequest());
        create(randomText(), "client-1", "10.005", "CARD").andExpect(status().isBadRequest());
        create(randomText(), "client-1", "10", "BITCOIN").andExpect(status().isBadRequest());
        create(" ", "client-1", "10", "CARD").andExpect(status().isBadRequest());
        create("x".repeat(101), "client-1", "10", "CARD").andExpect(status().isBadRequest());
        action("not-an-id", "capture").andExpect(status().isBadRequest());
    }

    @Test
    void unknown_payment_gives_404() throws Exception {
        String unknown = randomText();
        action(unknown, "capture").andExpect(status().isNotFound());
        read("", unknown).andExpect(status().isNotFound());
        read("/history", unknown).andExpect(status().isNotFound());
    }
}
