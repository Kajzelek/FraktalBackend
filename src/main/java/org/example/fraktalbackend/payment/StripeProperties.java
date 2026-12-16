package org.example.fraktalbackend.payment;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.payments.stripe")
public class StripeProperties {
    /** Klucz tajny Stripe: sk_test_... (tryb testowy) albo sk_live_... (produkcja). */
    private String secretKey;

    /** Sekret podpisu webhooka: whsec_... (z Dashboardu albo z `stripe listen`). */
    private String webhookSecret;

    /**
     * Dozwolone metody płatności, np. card, blik, p24. Stripe pokaże tylko te z nich, które są włączone
     * w Dashboardzie i pasują do waluty PLN. Pusta lista = wszystkie metody włączone w Dashboardzie.
     */
    private List<String> paymentMethods = new ArrayList<>(List.of("card", "blik", "p24"));

    /** Po ilu minutach nieopłacona sesja Checkout wygasa (Stripe wymaga min. 30). */
    private int sessionExpiryMinutes = 30;
}
