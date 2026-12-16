package org.example.fraktalbackend.payment;

/**
 * @param sessionId  identyfikator sesji u dostawcy (null dla płatności testowej)
 * @param paymentUrl adres strony płatności
 */
public record PaymentSession(String sessionId, String paymentUrl) {
}
