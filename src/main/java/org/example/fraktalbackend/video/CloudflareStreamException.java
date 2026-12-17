package org.example.fraktalbackend.video;

/** Błąd komunikacji z Cloudflare Stream (np. zły token API, brak sieci). */
public class CloudflareStreamException extends RuntimeException {
    public CloudflareStreamException(String message) {
        super(message);
    }

    public CloudflareStreamException(String message, Throwable cause) {
        super(message, cause);
    }
}
