package org.example.fraktalbackend.repository;

import org.example.fraktalbackend.model.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, UUID> {
    Optional<QuizAttempt> findFirstByQuizIdAndUserIdOrderBySubmittedAtDesc(UUID quizId, UUID userId);

    long countByQuizIdAndUserId(UUID quizId, UUID userId);

    @Query("select max(a.score) from QuizAttempt a where a.quiz.id = :quizId and a.user.id = :userId")
    Integer findBestScore(UUID quizId, UUID userId);
}
