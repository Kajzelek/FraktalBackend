package org.example.fraktalbackend.dto.quiz;

import java.util.UUID;

/** Odpowiedź do wyboru widziana przez ucznia (bez informacji, czy jest poprawna). */
public record QuizOptionResponse(UUID id, String content) {
}
