package org.example.fraktalbackend.model;

import java.math.BigDecimal;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(precision = 10, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    private LocalDateTime createdAt;
    private LocalDateTime paidAt;

    /** Dostawca, który obsłużył płatność, np. "stripe" albo "mock". */
    @Column(length = 32)
    private String paymentProvider;

    /** Identyfikator sesji płatności u dostawcy (dla Stripe: Checkout Session id "cs_..."). */
    @Column(unique = true)
    private String providerSessionId;

    /** Identyfikator samej płatności u dostawcy (dla Stripe: PaymentIntent id "pi_..."). */
    private String providerPaymentId;
}