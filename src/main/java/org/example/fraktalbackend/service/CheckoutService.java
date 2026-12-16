package org.example.fraktalbackend.service;

import lombok.RequiredArgsConstructor;
import org.example.fraktalbackend.dto.payment.PaymentInitResponse;
import org.example.fraktalbackend.model.Order;
import org.example.fraktalbackend.payment.PaymentProvider;
import org.example.fraktalbackend.payment.PaymentSession;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CheckoutService {
    private final OrderService orderService;
    private final PaymentProvider paymentProvider;

    public PaymentInitResponse checkout(UUID courseId, String userEmail) {
        Order order = orderService.findOrCreatePendingOrder(courseId, userEmail);
        PaymentSession session = paymentProvider.startPayment(order);
        orderService.attachPaymentSession(order, paymentProvider.name(), session.sessionId());

        return new PaymentInitResponse(order.getId(), session.paymentUrl());
    }
}
