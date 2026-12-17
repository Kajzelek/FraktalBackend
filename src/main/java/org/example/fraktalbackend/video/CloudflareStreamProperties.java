package org.example.fraktalbackend.video;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Ustawienia Cloudflare Stream. Wszystkie pola są opcjonalne: bez nich aplikacja działa,
 * a lekcje mogą używać zwykłych linków do wideo (np. w profilu dev).
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.video.cloudflare")
public class CloudflareStreamProperties {
    /** ID konta Cloudflare (Dashboard → prawa kolumna "Account ID"). */
    private String accountId;

    /** Token API z uprawnieniem Stream:Edit. Służy do sprawdzania filmów i włączania podpisanych linków. */
    private String apiToken;

    /** Kod klienta z adresu odtwarzacza: customer-<KOD>.cloudflarestream.com. */
    private String customerCode;

    /** ID klucza podpisującego (pole "id" z odpowiedzi POST /stream/keys). */
    private String signingKeyId;

    /** Klucz podpisujący: wartość pola "jwk" albo "pem" z odpowiedzi POST /stream/keys (zakodowana base64). */
    private String signingKey;

    /** Jak długo ważny jest podpisany link (Cloudflare pozwala na maks. 24 godziny). */
    private int tokenTtlMinutes = 120;

    /** Adres API Cloudflare (zmieniany tylko w testach). */
    private String apiBaseUrl = "https://api.cloudflare.com/client/v4";

    public boolean hasApiAccess() {
        return hasText(accountId) && hasText(apiToken);
    }

    public boolean hasSigningKey() {
        return hasText(signingKeyId) && hasText(signingKey);
    }

    /** Czy da się wygenerować podpisany link do odtwarzacza. */
    public boolean canSignPlayback() {
        return hasText(customerCode) && (hasSigningKey() || hasApiAccess());
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
