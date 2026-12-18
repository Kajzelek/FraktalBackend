package org.example.fraktalbackend.repository;

import org.example.fraktalbackend.model.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface QuizRepository extends JpaRepository<Quiz, UUID> {
    Optional<Quiz> findByLessonId(UUID lessonId);

    boolean existsByLessonIdAndQuestionsIsNotEmpty(UUID lessonId);
}
