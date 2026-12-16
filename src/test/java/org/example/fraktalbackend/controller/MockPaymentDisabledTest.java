package org.example.fraktalbackend.controller;

import org.example.fraktalbackend.model.Order;
import org.example.fraktalbackend.model.PaymentStatus;
import org.example.fraktalbackend.model.Role;
import org.example.fraktalbackend.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Przy płatnościach Stripe (wszystko poza profilem dev) student nie może sam oznaczyć zamówienia
 * jako opłaconego. Zamówienie może potwierdzić tylko admin.
 */
@SpringBootTest(properties = {
        "app.payments.provider=stripe",
        "app.payments.stripe.secret-key=sk_test_dummy",
        "app.payments.stripe.webhook-secret=" + StripeWebhookIntegrationTest.WEBHOOK_SECRET
})
class MockPaymentDisabledTest extends PaymentIntegrationTestBase {

    @Test
    void studentCannotMarkOwnOrderAsPaid() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);
        Order order = createPendingOrder(student);

        mockMvc.perform(post("/api/payments/mock/{orderId}/success", order.getId())
                        .header("Authorization", bearer(student)))
                .andExpect(status().isNotFound());

        assertThat(statusOf(order)).isEqualTo(PaymentStatus.PENDING);
        assertThat(hasEnrollment(student)).isFalse();
    }

    @Test
    void studentCannotUseAdminMarkPaidEndpoint() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);
        Order order = createPendingOrder(student);

        mockMvc.perform(patch("/api/admin/orders/{orderId}/mark-paid", order.getId())
                        .header("Authorization", bearer(student)))
                .andExpect(status().isForbidden());

        assertThat(statusOf(order)).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void adminCanMarkOrderAsPaid() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);
        User admin = createUser(Role.ROLE_ADMIN);
        Order order = createPendingOrder(student);

        mockMvc.perform(patch("/api/admin/orders/{orderId}/mark-paid", order.getId())
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk());

        assertThat(statusOf(order)).isEqualTo(PaymentStatus.PAID);
        assertThat(hasEnrollment(student)).isTrue();
    }
}
