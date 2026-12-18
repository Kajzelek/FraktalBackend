package org.example.fraktalbackend.dto.quiz;

import java.util.List;
import java.util.UUID;

/**
 * Quiz lekcji dla ucznia: zadania bez poprawnych odpowiedzi oraz podsumowanie jego podejść.
 * lastAttempt (z poprawnymi odpowiedziami i rozwiązaniami) jest pusty, dopóki uczeń nie wyśle quizu.
 */
public record QuizResponse(
        UUID id,
        UUID lessonId,
        String title,
        List<QuizQuestionResponse> questions,
        int maxScore,
        long attemptsCount,
        Integer bestScore,
        QuizAttemptResultResponse lastAttempt
) {
}
