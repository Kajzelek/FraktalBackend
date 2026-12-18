package org.example.fraktalbackend.dto.quiz;

import org.example.fraktalbackend.model.QuizQuestionType;

import java.util.List;
import java.util.UUID;

/** Zadanie widziane przez ucznia. Dla NUMERIC i SHORT_TEXT lista options jest pusta. */
public record QuizQuestionResponse(
        UUID id,
        int position,
        QuizQuestionType type,
        String prompt,
        int points,
        List<QuizOptionResponse> options
) {
}
