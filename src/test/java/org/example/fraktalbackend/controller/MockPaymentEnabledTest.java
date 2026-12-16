package org.example.fraktalbackend.controller;

import org.example.fraktalbackend.model.Order;
import org.example.fraktalbackend.model.PaymentStatus;
import org.example.fraktalbackend.model.Role;
import org.example.fraktalbackend.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * W trybie deweloperskim (app.payments.mock-enabled=true) symulowana płatność dalej działa.
 */
@SpringBootTest(properties = "app.payments.mock-enabled=true")
class MockPaymentEnabledTest extends PaymentIntegrationTestBase {

    @Test
    void studentCanCompleteMockPaymentInDevMode() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);
        Order order = createPendingOrder(student);

        mockMvc.perform(post("/api/payments/mock/{orderId}/success", order.getId())
                        .header("Authorization", bearer(student)))
                .andExpect(status().isOk());

        assertThat(statusOf(order)).isEqualTo(PaymentStatus.PAID);
        assertThat(hasEnrollment(student)).isTrue();
    }
}
