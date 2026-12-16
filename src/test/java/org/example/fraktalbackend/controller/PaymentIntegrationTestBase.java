package org.example.fraktalbackend.controller;

import org.example.fraktalbackend.model.Course;
import org.example.fraktalbackend.model.Order;
import org.example.fraktalbackend.model.PaymentStatus;
import org.example.fraktalbackend.model.Role;
import org.example.fraktalbackend.model.User;
import org.example.fraktalbackend.repository.CourseRepository;
import org.example.fraktalbackend.repository.EnrollmentRepository;
import org.example.fraktalbackend.repository.OrderRepository;
import org.example.fraktalbackend.repository.UserRepository;
import org.example.fraktalbackend.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;


@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class PaymentIntegrationTestBase {
    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JwtUtil jwtUtil;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected CourseRepository courseRepository;

    @Autowired
    protected OrderRepository orderRepository;

    @Autowired
    protected EnrollmentRepository enrollmentRepository;

    protected User createUser(Role role) {
        String email = role.name().toLowerCase() + "-" + UUID.randomUUID() + "@test.pl";
        return userRepository.save(User.builder()
                .firstName("Jan")
                .lastName("Testowy")
                .nickname("jan")
                .username(email)
                .email(email)
                .password("irrelevant")
                .role(role)
                .createdAt(LocalDateTime.now())
                .build());
    }

    protected Order createPendingOrder(User student) {
        Course course = courseRepository.save(Course.builder()
                .title("Kurs " + UUID.randomUUID())
                .price(new java.math.BigDecimal("199.00"))
                .published(true)
                .instructor(createUser(Role.ROLE_ADMIN))
                .createdAt(LocalDateTime.now())
                .build());
        return orderRepository.save(Order.builder()
                .user(student)
                .course(course)
                .amount(new java.math.BigDecimal("199.00"))
                .status(PaymentStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build());
    }

    protected String bearer(User user) {
        return "Bearer " + jwtUtil.generateToken(user.getEmail());
    }

    protected PaymentStatus statusOf(Order order) {
        return orderRepository.findById(order.getId()).orElseThrow().getStatus();
    }

    protected boolean hasEnrollment(User user) {
        return enrollmentRepository.findAll().stream()
                .anyMatch(enrollment -> enrollment.getUser().getId().equals(user.getId()));
    }
}
