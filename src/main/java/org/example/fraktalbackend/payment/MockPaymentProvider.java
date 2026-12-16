package org.example.fraktalbackend.payment;

import org.example.fraktalbackend.model.Order;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Symulowana bramka do pracy lokalnej (profil dev). Kieruje na ekran płatności testowej we frontendzie.
 */
@Component
@ConditionalOnProperty(name = "app.payments.provider", havingValue = "mock")
public class MockPaymentProvider implements PaymentProvider {
    private final String frontendUrl;

    public MockPaymentProvider(@Value("${app.frontend-url}") String frontendUrl) {
        this.frontendUrl = frontendUrl.endsWith("/")
                ? frontendUrl.substring(0, frontendUrl.length() - 1)
                : frontendUrl;
    }

    @Override
    public String name() {
        return "mock";
    }

    @Override
    public PaymentSession startPayment(Order order) {
        return new PaymentSession(null, frontendUrl + "/payment/mock?orderId=" + order.getId());
    }
}
