package org.example.fraktalbackend.controller;

import com.stripe.net.Webhook;
import org.example.fraktalbackend.model.Order;
import org.example.fraktalbackend.model.PaymentStatus;
import org.example.fraktalbackend.model.Role;
import org.example.fraktalbackend.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Webhook Stripe: podpisane zdarzenia zmieniają status zamówienia i nadają dostęp; niepodpisane są odrzucane.
 * Nie łączy się ze Stripe: zdarzenia są budowane i podpisywane lokalnie tym samym algorytmem co Stripe.
 */
@SpringBootTest(properties = {
        "app.payments.provider=stripe",
        "app.payments.stripe.secret-key=sk_test_dummy",
        "app.payments.stripe.webhook-secret=" + StripeWebhookIntegrationTest.WEBHOOK_SECRET
})
class StripeWebhookIntegrationTest extends PaymentIntegrationTestBase {
    static final String WEBHOOK_SECRET = "whsec_test_secret";
    private static final String WEBHOOK_URL = "/api/payments/stripe/webhook";

    @Test
    void completedPaidSessionMarksOrderPaidAndGrantsAccess() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);
        Order order = createPendingOrderWithSession(student, "cs_test_paid");

        sendEvent(event("checkout.session.completed", "cs_test_paid", order, "paid"))
                .andExpect(status().isOk());

        Order saved = orderRepository.findById(order.getId()).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(saved.getPaidAt()).isNotNull();
        assertThat(saved.getProviderPaymentId()).isEqualTo("pi_test_123");
        assertThat(hasEnrollment(student)).isTrue();
    }

    @Test
    void repeatedWebhookIsHarmless() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);
        Order order = createPendingOrderWithSession(student, "cs_test_repeat");
        String payload = event("checkout.session.completed", "cs_test_repeat", order, "paid");

        sendEvent(payload).andExpect(status().isOk());
        sendEvent(payload).andExpect(status().isOk());

        assertThat(statusOf(order)).isEqualTo(PaymentStatus.PAID);
        assertThat(enrollmentRepository.findAll().stream()
                .filter(enrollment -> enrollment.getUser().getId().equals(student.getId()))
                .count()).isEqualTo(1);
    }

    @Test
    void completedButUnpaidSessionWaitsForAsyncConfirmation() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);
        Order order = createPendingOrderWithSession(student, "cs_test_async");

        sendEvent(event("checkout.session.completed", "cs_test_async", order, "unpaid"))
                .andExpect(status().isOk());
        assertThat(statusOf(order)).isEqualTo(PaymentStatus.PENDING);
        assertThat(hasEnrollment(student)).isFalse();

        sendEvent(event("checkout.session.async_payment_succeeded", "cs_test_async", order, "paid"))
                .andExpect(status().isOk());
        assertThat(statusOf(order)).isEqualTo(PaymentStatus.PAID);
        assertThat(hasEnrollment(student)).isTrue();
    }

    @Test
    void failedAsyncPaymentMarksOrderFailed() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);
        Order order = createPendingOrderWithSession(student, "cs_test_failed");

        sendEvent(event("checkout.session.async_payment_failed", "cs_test_failed", order, "unpaid"))
                .andExpect(status().isOk());

        assertThat(statusOf(order)).isEqualTo(PaymentStatus.FAILED);
        assertThat(hasEnrollment(student)).isFalse();
    }

    @Test
    void expiredSessionCancelsOrder() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);
        Order order = createPendingOrderWithSession(student, "cs_test_expired");

        sendEvent(event("checkout.session.expired", "cs_test_expired", order, "unpaid"))
                .andExpect(status().isOk());

        assertThat(statusOf(order)).isEqualTo(PaymentStatus.CANCELLED);
    }

    @Test
    void expiredOldSessionDoesNotCancelNewerPaymentAttempt() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);
        Order order = createPendingOrderWithSession(student, "cs_test_new");

        sendEvent(event("checkout.session.expired", "cs_test_old", order, "unpaid"))
                .andExpect(status().isOk());

        assertThat(statusOf(order)).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void webhookWithInvalidSignatureIsRejected() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);
        Order order = createPendingOrderWithSession(student, "cs_test_forged");
        String payload = event("checkout.session.completed", "cs_test_forged", order, "paid");

        mockMvc.perform(post(WEBHOOK_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Stripe-Signature", "t=" + Webhook.Util.getTimeNow() + ",v1=forged")
                        .content(payload))
                .andExpect(status().isBadRequest());

        assertThat(statusOf(order)).isEqualTo(PaymentStatus.PENDING);
        assertThat(hasEnrollment(student)).isFalse();
    }

    @Test
    void webhookWithoutSignatureIsRejected() throws Exception {
        mockMvc.perform(post(WEBHOOK_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    private Order createPendingOrderWithSession(User student, String sessionId) {
        Order order = createPendingOrder(student);
        order.setPaymentProvider("stripe");
        order.setProviderSessionId(sessionId);
        return orderRepository.save(order);
    }

    private org.springframework.test.web.servlet.ResultActions sendEvent(String payload) throws Exception {
        long timestamp = Webhook.Util.getTimeNow();
        String signature = Webhook.Util.computeHmacSha256(WEBHOOK_SECRET, timestamp + "." + payload);

        return mockMvc.perform(post(WEBHOOK_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Stripe-Signature", "t=" + timestamp + ",v1=" + signature)
                .content(payload));
    }

    private static String event(String type, String sessionId, Order order, String paymentStatus) {
        return """
                {
                  "id": "evt_%s",
                  "object": "event",
                  "api_version": "%s",
                  "type": "%s",
                  "data": {
                    "object": {
                      "id": "%s",
                      "object": "checkout.session",
                      "client_reference_id": "%s",
                      "metadata": {"orderId": "%s"},
                      "payment_status": "%s",
                      "payment_intent": "pi_test_123",
                      "amount_total": 19900,
                      "currency": "pln"
                    }
                  }
                }
                """.formatted(sessionId, com.stripe.Stripe.API_VERSION, type, sessionId,
                order.getId(), order.getId(), paymentStatus);
    }
}
