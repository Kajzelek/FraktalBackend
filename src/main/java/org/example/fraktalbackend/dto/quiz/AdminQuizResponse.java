package org.example.fraktalbackend.dto.quiz;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record AdminQuizResponse(
        UUID id,
        UUID lessonId,
        String title,
        LocalDateTime updatedAt,
        List<AdminQuizQuestionResponse> questions
) {
}
