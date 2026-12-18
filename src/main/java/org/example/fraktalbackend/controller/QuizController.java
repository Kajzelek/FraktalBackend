package org.example.fraktalbackend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.fraktalbackend.dto.quiz.AdminQuizRequest;
import org.example.fraktalbackend.dto.quiz.AdminQuizResponse;
import org.example.fraktalbackend.dto.quiz.QuizAttemptResultResponse;
import org.example.fraktalbackend.dto.quiz.QuizResponse;
import org.example.fraktalbackend.dto.quiz.SubmitQuizAttemptRequest;
import org.example.fraktalbackend.service.QuizService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class QuizController {
    private final QuizService quizService;

    @GetMapping("/lessons/{lessonId}/quiz")
    public ResponseEntity<QuizResponse> getLessonQuiz(@PathVariable UUID lessonId, Authentication authentication) {
        return ResponseEntity.ok(quizService.getLessonQuiz(lessonId, authentication.getName()));
    }

    @PostMapping("/quizzes/{quizId}/attempts")
    public ResponseEntity<QuizAttemptResultResponse> submitAttempt(
            @PathVariable UUID quizId,
            @Valid @RequestBody SubmitQuizAttemptRequest request,
            Authentication authentication
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(quizService.submitAttempt(quizId, request, authentication.getName()));
    }

    @GetMapping("/admin/lessons/{lessonId}/quiz")
    public ResponseEntity<AdminQuizResponse> getAdminQuiz(@PathVariable UUID lessonId) {
        return ResponseEntity.ok(quizService.getAdminQuiz(lessonId));
    }

    @PutMapping("/admin/lessons/{lessonId}/quiz")
    public ResponseEntity<AdminQuizResponse> saveLessonQuiz(
            @PathVariable UUID lessonId,
            @Valid @RequestBody AdminQuizRequest request
    ) {
        return ResponseEntity.ok(quizService.saveLessonQuiz(lessonId, request));
    }

    @DeleteMapping("/admin/lessons/{lessonId}/quiz")
    public ResponseEntity<Void> deleteLessonQuiz(@PathVariable UUID lessonId) {
        quizService.deleteLessonQuiz(lessonId);
        return ResponseEntity.noContent().build();
    }
}
