package org.example.fraktalbackend.dto.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record AdminQuizRequest(
        String title,
        @NotEmpty(message = "Quiz musi mieć co najmniej jedno zadanie") @Valid List<AdminQuizQuestionRequest> questions
) {
}
