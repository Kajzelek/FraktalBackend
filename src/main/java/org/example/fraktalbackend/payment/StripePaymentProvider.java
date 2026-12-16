package org.example.fraktalbackend.payment;

import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;
import com.stripe.param.checkout.SessionCreateParams;
import lombok.extern.slf4j.Slf4j;
import org.example.fraktalbackend.model.Order;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;

/**
 * Płatności przez Stripe Checkout (strona płatności hostowana przez Stripe: BLIK, Przelewy24, karty).
 * Dostęp do kursu nadaje dopiero webhook ({@link StripeWebhookService}), nie powrót przeglądarki.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.payments.provider", havingValue = "stripe", matchIfMissing = true)
public class StripePaymentProvider implements PaymentProvider {
    static final String CURRENCY = "pln";
    static final String ORDER_ID_METADATA = "orderId";

    private final StripeClient stripeClient;
    private final StripeProperties properties;
    private final String frontendUrl;

    public StripePaymentProvider(
            StripeClient stripeClient,
            StripeProperties properties,
            @Value("${app.frontend-url}") String frontendUrl
    ) {
        this.stripeClient = stripeClient;
        this.properties = properties;
        this.frontendUrl = frontendUrl.endsWith("/")
                ? frontendUrl.substring(0, frontendUrl.length() - 1)
                : frontendUrl;
    }

    @Override
    public String name() {
        return "stripe";
    }

    @Override
    public PaymentSession startPayment(Order order) {
        try {
            Session existing = findOpenSession(order);
            if (existing != null) {
                return new PaymentSession(existing.getId(), existing.getUrl());
            }

            // Klucz idempotencji chroni przed dwiema sesjami przy podwójnym kliknięciu "Kup".
            RequestOptions options = RequestOptions.builder()
                    .setIdempotencyKey("checkout-" + order.getId() + "-" + UUID.randomUUID())
                    .build();
            Session session = stripeClient.v1().checkout().sessions().create(buildSessionParams(order), options);
            return new PaymentSession(session.getId(), session.getUrl());
        } catch (StripeException exception) {
            log.error("Stripe: nie udało się utworzyć sesji Checkout dla zamówienia {}", order.getId(), exception);
            throw new PaymentProviderException("Nie udało się rozpocząć płatności. Spróbuj ponownie za chwilę.", exception);
        }
    }

    private Session findOpenSession(Order order) throws StripeException {
        if (order.getProviderSessionId() == null || !name().equals(order.getPaymentProvider())) {
            return null;
        }

        Session session = stripeClient.v1().checkout().sessions().retrieve(order.getProviderSessionId());
        return "open".equals(session.getStatus()) ? session : null;
    }

    SessionCreateParams buildSessionParams(Order order) {
        String orderId = order.getId().toString();
        String returnUrl = frontendUrl + "/payment/return?orderId=" + orderId;
        int expiryMinutes = Math.max(30, properties.getSessionExpiryMinutes());

        SessionCreateParams.Builder builder = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setCurrency(CURRENCY)
                .setLocale(SessionCreateParams.Locale.PL)
                .setClientReferenceId(orderId)
                .putMetadata(ORDER_ID_METADATA, orderId)
                .setPaymentIntentData(SessionCreateParams.PaymentIntentData.builder()
                        .putMetadata(ORDER_ID_METADATA, orderId)
                        .setDescription(order.getCourse().getTitle())
                        .build())
                .setCustomerEmail(order.getUser().getEmail())
                .setSuccessUrl(returnUrl)
                .setCancelUrl(returnUrl + "&cancelled=true")
                .setExpiresAt(Instant.now().plus(expiryMinutes, ChronoUnit.MINUTES).getEpochSecond())
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency(CURRENCY)
                                .setUnitAmount(toMinorUnits(order.getAmount()))
                                .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName(order.getCourse().getTitle())
                                        .build())
                                .build())
                        .build());

        for (String method : properties.getPaymentMethods()) {
            if (method != null && !method.isBlank()) {
                builder.addAllowedPaymentMethodType(parseMethod(method));
            }
        }

        return builder.build();
    }

    /** 199.00 zł -> 19900 groszy. */
    static long toMinorUnits(BigDecimal amount) {
        return amount.movePointRight(2).longValueExact();
    }

    private static SessionCreateParams.AllowedPaymentMethodType parseMethod(String method) {
        String value = method.trim().toLowerCase(Locale.ROOT);
        for (SessionCreateParams.AllowedPaymentMethodType type : SessionCreateParams.AllowedPaymentMethodType.values()) {
            if (value.equals(type.getValue())) {
                return type;
            }
        }
        throw new IllegalStateException("Nieznana metoda płatności Stripe w STRIPE_PAYMENT_METHODS: " + method);
    }
}
