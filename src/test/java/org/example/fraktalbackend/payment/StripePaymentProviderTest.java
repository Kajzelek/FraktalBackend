package org.example.fraktalbackend.payment;

import com.stripe.StripeClient;
import com.stripe.param.checkout.SessionCreateParams;
import org.example.fraktalbackend.model.Course;
import org.example.fraktalbackend.model.Order;
import org.example.fraktalbackend.model.PaymentStatus;
import org.example.fraktalbackend.model.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StripePaymentProviderTest {

    @Test
    void buildsPlnCheckoutSessionForCourseOrder() {
        StripePaymentProvider provider = provider(List.of("card", "blik", "p24"));
        Order order = order(new BigDecimal("199.00"));

        SessionCreateParams params = provider.buildSessionParams(order);

        assertThat(params.getMode()).isEqualTo(SessionCreateParams.Mode.PAYMENT);
        assertThat(params.getCurrency()).isEqualTo("pln");
        assertThat(params.getClientReferenceId()).isEqualTo(order.getId().toString());
        assertThat(params.getMetadata()).containsEntry("orderId", order.getId().toString());
        assertThat(params.getCustomerEmail()).isEqualTo("kupujacy@test.pl");
        assertThat(params.getSuccessUrl()).isEqualTo("http://localhost:5173/payment/return?orderId=" + order.getId());
        assertThat(params.getCancelUrl()).endsWith("&cancelled=true");
        assertThat(params.getExpiresAt()).isGreaterThan(Instant.now().plusSeconds(29 * 60).getEpochSecond());

        SessionCreateParams.LineItem item = params.getLineItems().get(0);
        assertThat(item.getQuantity()).isEqualTo(1L);
        assertThat(item.getPriceData().getUnitAmount()).isEqualTo(19900L);
        assertThat(item.getPriceData().getProductData().getName()).isEqualTo("Matura podstawowa");

        assertThat(params.getAllowedPaymentMethodTypes()).containsExactly(
                SessionCreateParams.AllowedPaymentMethodType.CARD,
                SessionCreateParams.AllowedPaymentMethodType.BLIK,
                SessionCreateParams.AllowedPaymentMethodType.P24
        );
    }

    @Test
    void emptyMethodListLeavesChoiceToDashboard() {
        SessionCreateParams params = provider(List.of()).buildSessionParams(order(new BigDecimal("349.99")));

        assertThat(params.getAllowedPaymentMethodTypes()).isNull();
        assertThat(params.getLineItems().get(0).getPriceData().getUnitAmount()).isEqualTo(34999L);
    }

    @Test
    void unknownPaymentMethodFailsLoudly() {
        assertThatThrownBy(() -> provider(List.of("blikk")).buildSessionParams(order(new BigDecimal("10.00"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("blikk");
    }

    @Test
    void convertsZlotyToGrosze() {
        assertThat(StripePaymentProvider.toMinorUnits(new BigDecimal("199.00"))).isEqualTo(19900L);
        assertThat(StripePaymentProvider.toMinorUnits(new BigDecimal("0.10"))).isEqualTo(10L);
        assertThat(StripePaymentProvider.toMinorUnits(new BigDecimal("1499.5"))).isEqualTo(149950L);
    }

    private static StripePaymentProvider provider(List<String> methods) {
        StripeProperties properties = new StripeProperties();
        properties.setPaymentMethods(methods);
        return new StripePaymentProvider(new StripeClient("sk_test_dummy"), properties, "http://localhost:5173/");
    }

    private static Order order(BigDecimal amount) {
        User user = User.builder().id(UUID.randomUUID()).email("kupujacy@test.pl").build();
        Course course = Course.builder().id(UUID.randomUUID()).title("Matura podstawowa").price(amount).build();
        return Order.builder()
                .id(UUID.randomUUID())
                .user(user)
                .course(course)
                .amount(amount)
                .status(PaymentStatus.PENDING)
                .build();
    }
}
