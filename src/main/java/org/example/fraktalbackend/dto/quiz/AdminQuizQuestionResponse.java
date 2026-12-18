package org.example.fraktalbackend.dto.quiz;

import org.example.fraktalbackend.model.QuizQuestionType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record AdminQuizQuestionResponse(
        UUID id,
        int position,
        QuizQuestionType type,
        String prompt,
        String explanation,
        int points,
        List<AdminQuizOptionResponse> options,
        String numericAnswer,
        BigDecimal numericTolerance,
        List<String> acceptedAnswers
) {
}
