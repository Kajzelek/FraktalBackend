package org.example.fraktalbackend.dto.quiz;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record QuizAttemptResultResponse(
        UUID id,
        int score,
        int maxScore,
        LocalDateTime submittedAt,
        List<QuizQuestionResultResponse> questions
) {
}
