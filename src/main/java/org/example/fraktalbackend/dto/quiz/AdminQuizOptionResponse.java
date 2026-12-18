package org.example.fraktalbackend.dto.quiz;

import java.util.UUID;

public record AdminQuizOptionResponse(UUID id, String content, boolean correct) {
}
