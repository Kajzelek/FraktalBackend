package org.example.fraktalbackend.payment;

import org.example.fraktalbackend.model.Order;

/**
 * Dostawca płatności. Aktywny jest dokładnie jeden, wybierany właściwością app.payments.provider
 * (stripe albo mock).
 */
public interface PaymentProvider {
    /** Krótka nazwa zapisywana przy zamówieniu, np. "stripe". */
    String name();

    /**
     * Rozpoczyna (albo wznawia, jeśli poprzednia sesja jest wciąż otwarta) płatność za zamówienie
     * i zwraca adres, na który frontend ma przekierować kupującego.
     */
    PaymentSession startPayment(Order order);
}
