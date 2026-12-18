package org.example.fraktalbackend.dto.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.example.fraktalbackend.model.QuizQuestionType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Zadanie w edytorze admina. Wypełniamy pola zależnie od typu:
 * options dla pytań wyboru, numericAnswer (+ opcjonalnie numericTolerance) dla NUMERIC, acceptedAnswers dla SHORT_TEXT.
 */
public record AdminQuizQuestionRequest(
        UUID id,
        @NotNull(message = "Wybierz typ zadania") QuizQuestionType type,
        @NotBlank(message = "Treść zadania nie może być pusta") String prompt,
        String explanation,
        @Min(value = 1, message = "Zadanie musi być warte co najmniej 1 punkt") Integer points,
        @Valid List<AdminQuizOptionRequest> options,
        String numericAnswer,
        BigDecimal numericTolerance,
        List<String> acceptedAnswers
) {
}
