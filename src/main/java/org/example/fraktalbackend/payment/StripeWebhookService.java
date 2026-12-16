package org.example.fraktalbackend.payment;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.fraktalbackend.service.OrderService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Obsługa zdarzeń Stripe. To jedyne miejsce, które oznacza zamówienie jako opłacone przy płatnościach Stripe.
 *
 * <ul>
 *   <li>checkout.session.completed z payment_status=paid: karta, BLIK i P24 opłacone od razu</li>
 *   <li>checkout.session.async_payment_succeeded: płatność potwierdzona z opóźnieniem</li>
 *   <li>checkout.session.async_payment_failed: płatność odrzucona</li>
 *   <li>checkout.session.expired: kupujący nie zapłacił przed wygaśnięciem sesji</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.payments.provider", havingValue = "stripe", matchIfMissing = true)
public class StripeWebhookService {
    private final StripeProperties properties;
    private final OrderService orderService;

    public void handle(String payload, String signatureHeader) throws SignatureVerificationException {
        Event event = Webhook.constructEvent(payload, signatureHeader, properties.getWebhookSecret());

        switch (event.getType()) {
            case "checkout.session.completed" -> {
                Session session = session(event);
                if ("paid".equals(session.getPaymentStatus()) || "no_payment_required".equals(session.getPaymentStatus())) {
                    confirm(session);
                } else {
                    log.info("Stripe: sesja {} zakończona, czekamy na potwierdzenie płatności", session.getId());
                }
            }
            case "checkout.session.async_payment_succeeded" -> confirm(session(event));
            case "checkout.session.async_payment_failed" -> {
                Session session = session(event);
                withOrderId(session, orderId -> orderService.failProviderPayment(orderId, session.getId()));
            }
            case "checkout.session.expired" -> {
                Session session = session(event);
                withOrderId(session, orderId -> orderService.expireProviderPayment(orderId, session.getId()));
            }
            default -> log.debug("Stripe: pomijam zdarzenie {}", event.getType());
        }
    }

    private void confirm(Session session) {
        withOrderId(session, orderId ->
                orderService.confirmProviderPayment(orderId, session.getId(), session.getPaymentIntent()));
    }

    private void withOrderId(Session session, java.util.function.Consumer<UUID> action) {
        String reference = session.getClientReferenceId();
        if (reference == null && session.getMetadata() != null) {
            reference = session.getMetadata().get(StripePaymentProvider.ORDER_ID_METADATA);
        }
        if (reference == null) {
            log.warn("Stripe: sesja {} nie ma identyfikatora zamówienia, pomijam", session.getId());
            return;
        }
        action.accept(UUID.fromString(reference));
    }

    private static Session session(Event event) {
        // Gdy wersja API webhooka różni się od wersji biblioteki, getObject() jest pusty; wtedy czytamy "na siłę".
        StripeObject object = event.getDataObjectDeserializer().getObject().orElseGet(() -> {
            try {
                return event.getDataObjectDeserializer().deserializeUnsafe();
            } catch (Exception exception) {
                throw new IllegalStateException("Nie można odczytać zdarzenia Stripe " + event.getId(), exception);
            }
        });
        return (Session) object;
    }
}
