package org.example.fraktalbackend.payment;

import com.stripe.StripeClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(StripeProperties.class)
public class StripeConfig {

    @Bean
    @ConditionalOnProperty(name = "app.payments.provider", havingValue = "stripe", matchIfMissing = true)
    public StripeClient stripeClient(StripeProperties properties) {
        if (isBlank(properties.getSecretKey()) || isBlank(properties.getWebhookSecret())) {
            throw new IllegalStateException(
                    "Płatności Stripe są włączone (app.payments.provider=stripe), ale brakuje kluczy. "
                            + "Ustaw zmienne STRIPE_SECRET_KEY i STRIPE_WEBHOOK_SECRET albo uruchom aplikację "
                            + "w profilu dev (płatności testowe bez Stripe)."
            );
        }
        return new StripeClient(properties.getSecretKey());
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
