package org.example.fraktalbackend.dto.quiz;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

/** id podajemy przy edycji istniejącej odpowiedzi, żeby zachować historię podejść uczniów. */
public record AdminQuizOptionRequest(
        UUID id,
        @NotBlank(message = "Treść odpowiedzi nie może być pusta") String content,
        boolean correct
) {
}
