package org.example.fraktalbackend.dto.quiz;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/** Odpowiedź na jedno zadanie: optionIds dla pytań wyboru, value dla liczbowych i tekstowych. */
public record QuizAnswerRequest(
        @NotNull UUID questionId,
        List<UUID> optionIds,
        String value
) {
}
