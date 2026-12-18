package org.example.fraktalbackend.dto.quiz;

import java.util.List;
import java.util.UUID;

/**
 * Wynik jednego zadania po wysłaniu: co zaznaczył uczeń, co było poprawne i rozwiązanie.
 * correctAnswers to poprawne odpowiedzi do wyświetlenia dla NUMERIC i SHORT_TEXT.
 */
public record QuizQuestionResultResponse(
        UUID questionId,
        boolean correct,
        int pointsAwarded,
        int points,
        List<UUID> selectedOptionIds,
        String value,
        List<UUID> correctOptionIds,
        List<String> correctAnswers,
        String explanation
) {
}
