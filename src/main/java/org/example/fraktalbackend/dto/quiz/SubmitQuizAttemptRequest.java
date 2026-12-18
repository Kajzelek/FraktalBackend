package org.example.fraktalbackend.dto.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record SubmitQuizAttemptRequest(
        @NotNull @Valid List<QuizAnswerRequest> answers
) {
}
