package org.example.fraktalbackend.controller;

import com.stripe.exception.SignatureVerificationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.fraktalbackend.payment.StripeWebhookService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Adres, który podajesz w Stripe Dashboard -> Developers -> Webhooks: https://twoja-domena/api/payments/stripe/webhook
 * Nie wymaga logowania; autentyczność sprawdza podpis Stripe-Signature.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.payments.provider", havingValue = "stripe", matchIfMissing = true)
public class StripeWebhookController {
    private final StripeWebhookService webhookService;

    @PostMapping("/api/payments/stripe/webhook")
    public ResponseEntity<Void> handleWebhook(
            @RequestBody String payload,
            @RequestHeader(name = "Stripe-Signature", required = false) String signature
    ) {
        if (signature == null) {
            return ResponseEntity.badRequest().build();
        }
        try {
            webhookService.handle(payload, signature);
            return ResponseEntity.ok().build();
        } catch (SignatureVerificationException exception) {
            log.warn("Stripe: odrzucono webhook z nieprawidłowym podpisem");
            return ResponseEntity.badRequest().build();
        }
    }
}
