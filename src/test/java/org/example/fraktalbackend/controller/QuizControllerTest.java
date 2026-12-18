package org.example.fraktalbackend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.fraktalbackend.model.Chapter;
import org.example.fraktalbackend.model.Course;
import org.example.fraktalbackend.model.Enrollment;
import org.example.fraktalbackend.model.Lesson;
import org.example.fraktalbackend.model.Role;
import org.example.fraktalbackend.model.User;
import org.example.fraktalbackend.repository.ChapterRepository;
import org.example.fraktalbackend.repository.LessonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Quizy w lekcjach: admin układa quiz, uczeń z dostępem rozwiązuje, a serwer sprawdza odpowiedzi.
 * Poprawne odpowiedzi nie wychodzą do ucznia przed wysłaniem.
 */
@SpringBootTest
class QuizControllerTest extends PaymentIntegrationTestBase {
    @Autowired
    private ChapterRepository chapterRepository;

    @Autowired
    private LessonRepository lessonRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private User admin;
    private Course course;
    private Lesson paidLesson;
    private Lesson freeLesson;

    @BeforeEach
    void setUp() {
        admin = createUser(Role.ROLE_ADMIN);
        course = courseRepository.save(Course.builder()
                .title("Kurs " + UUID.randomUUID())
                .price(new BigDecimal("349.00"))
                .published(true)
                .instructor(admin)
                .createdAt(LocalDateTime.now())
                .build());
        Chapter chapter = chapterRepository.save(Chapter.builder().title("Funkcje").position(0).course(course).build());
        freeLesson = lessonRepository.save(Lesson.builder().title("Wstęp").position(0).isFree(true).chapter(chapter).build());
        paidLesson = lessonRepository.save(Lesson.builder().title("Płatna").position(1).isFree(false).chapter(chapter).build());
    }

    @Test
    void studentSolvesQuizAndServerGradesIt() throws Exception {
        JsonNode saved = saveQuiz(paidLesson, sampleQuiz());
        User student = createUser(Role.ROLE_STUDENT);
        enroll(student);

        String quizJson = mockMvc.perform(get("/api/lessons/{id}/quiz", paidLesson.getId())
                        .header("Authorization", bearer(student)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxScore").value(5))
                .andExpect(jsonPath("$.attemptsCount").value(0))
                .andExpect(jsonPath("$.lastAttempt").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        // Przed wysłaniem uczeń nie widzi, które odpowiedzi są poprawne.
        assertThat(quizJson).doesNotContain("correct").doesNotContain("numericAnswer").doesNotContain("sqrt(3)+1");
        JsonNode quiz = objectMapper.readTree(quizJson);
        assertThat(quiz.at("/questions/2/options")).isEmpty();

        JsonNode single = saved.at("/questions/0");
        JsonNode multiple = saved.at("/questions/1");
        String correctSingle = single.at("/options/0/id").asText();
        String wrongMultiple = multiple.at("/options/0/id").asText();

        Map<String, Object> attempt = Map.of("answers", List.of(
                Map.of("questionId", single.get("id").asText(), "optionIds", List.of(correctSingle)),
                Map.of("questionId", multiple.get("id").asText(), "optionIds", List.of(wrongMultiple)),
                Map.of("questionId", saved.at("/questions/2/id").asText(), "value", "3/4"),
                Map.of("questionId", saved.at("/questions/3/id").asText(), "value", " SQRT(3) + 1 ")
        ));
        mockMvc.perform(post("/api/quizzes/{id}/attempts", saved.get("id").asText())
                        .header("Authorization", bearer(student))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(attempt)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(3))
                .andExpect(jsonPath("$.maxScore").value(5))
                .andExpect(jsonPath("$.questions[0].correct").value(true))
                .andExpect(jsonPath("$.questions[1].correct").value(false))
                .andExpect(jsonPath("$.questions[1].correctOptionIds.length()").value(2))
                .andExpect(jsonPath("$.questions[2].correct").value(true))
                .andExpect(jsonPath("$.questions[2].correctAnswers[0]").value("0,75"))
                .andExpect(jsonPath("$.questions[3].correct").value(true))
                .andExpect(jsonPath("$.questions[0].explanation").value("Bo tak."));

        mockMvc.perform(get("/api/lessons/{id}/quiz", paidLesson.getId())
                        .header("Authorization", bearer(student)))
                .andExpect(jsonPath("$.attemptsCount").value(1))
                .andExpect(jsonPath("$.bestScore").value(3))
                .andExpect(jsonPath("$.lastAttempt.score").value(3));

        mockMvc.perform(get("/api/lessons/{id}/play", paidLesson.getId())
                        .header("Authorization", bearer(student)))
                .andExpect(jsonPath("$.hasQuiz").value(true));
    }

    @Test
    void paidQuizIsOnlyForBuyersButFreeLessonQuizIsOpen() throws Exception {
        JsonNode paidQuiz = saveQuiz(paidLesson, sampleQuiz());
        saveQuiz(freeLesson, sampleQuiz());
        User student = createUser(Role.ROLE_STUDENT);

        mockMvc.perform(get("/api/lessons/{id}/quiz", paidLesson.getId())
                        .header("Authorization", bearer(student)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/quizzes/{id}/attempts", paidQuiz.get("id").asText())
                        .header("Authorization", bearer(student))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[]}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/lessons/{id}/quiz", freeLesson.getId())
                        .header("Authorization", bearer(student)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/lessons/{id}/quiz", freeLesson.getId()))
                .andExpect(status().isUnauthorized());

        course.setPublished(false);
        courseRepository.save(course);
        mockMvc.perform(get("/api/lessons/{id}/quiz", freeLesson.getId())
                        .header("Authorization", bearer(student)))
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyAdminEditsQuizAndEditKeepsIds() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);
        mockMvc.perform(put("/api/admin/lessons/{id}/quiz", paidLesson.getId())
                        .header("Authorization", bearer(student))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleQuiz())))
                .andExpect(status().isForbidden());

        JsonNode saved = saveQuiz(paidLesson, sampleQuiz());
        String firstQuestionId = saved.at("/questions/0/id").asText();
        String firstOptionId = saved.at("/questions/0/options/0/id").asText();

        // Edycja: zmiana treści pierwszego zadania, usunięcie reszty.
        Map<String, Object> edited = Map.of("title", "Sprawdź się", "questions", List.of(Map.of(
                "id", firstQuestionId,
                "type", "SINGLE_CHOICE",
                "prompt", "Nowa treść $x^2$",
                "points", 2,
                "options", List.of(
                        Map.of("id", firstOptionId, "content", "$2$", "correct", true),
                        Map.of("content", "$3$", "correct", false)
                ))));
        mockMvc.perform(put("/api/admin/lessons/{id}/quiz", paidLesson.getId())
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(edited)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Sprawdź się"))
                .andExpect(jsonPath("$.questions.length()").value(1))
                .andExpect(jsonPath("$.questions[0].id").value(firstQuestionId))
                .andExpect(jsonPath("$.questions[0].options[0].id").value(firstOptionId))
                .andExpect(jsonPath("$.questions[0].prompt").value("Nowa treść $x^2$"));

        mockMvc.perform(delete("/api/admin/lessons/{id}/quiz", paidLesson.getId())
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/admin/lessons/{id}/quiz", paidLesson.getId())
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidQuizIsRejectedWithReadableMessage() throws Exception {
        Map<String, Object> noCorrect = Map.of("questions", List.of(Map.of(
                "type", "SINGLE_CHOICE",
                "prompt", "Ile to $2+2$?",
                "options", List.of(Map.of("content", "3", "correct", false), Map.of("content", "5", "correct", false))
        )));
        mockMvc.perform(put("/api/admin/lessons/{id}/quiz", paidLesson.getId())
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(noCorrect)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Zadanie 1: zaznacz dokładnie jedną poprawną odpowiedź"));

        Map<String, Object> badNumber = Map.of("questions", List.of(Map.of(
                "type", "NUMERIC", "prompt", "Ile?", "numericAnswer", "dużo")));
        mockMvc.perform(put("/api/admin/lessons/{id}/quiz", paidLesson.getId())
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badNumber)))
                .andExpect(status().isBadRequest());
    }

    private Map<String, Object> sampleQuiz() {
        return Map.of("questions", List.of(
                Map.of("type", "SINGLE_CHOICE", "prompt", "Ile to $2^1$?", "explanation", "Bo tak.", "points", 1,
                        "options", List.of(Map.of("content", "$2$", "correct", true), Map.of("content", "$4$", "correct", false))),
                Map.of("type", "MULTIPLE_CHOICE", "prompt", "Miejsca zerowe $x^2-6x+5$", "points", 2,
                        "options", List.of(
                                Map.of("content", "$-1$", "correct", false),
                                Map.of("content", "$1$", "correct", true),
                                Map.of("content", "$5$", "correct", true))),
                Map.of("type", "NUMERIC", "prompt", "Ile to $\\frac{3}{4}$?", "numericAnswer", "0,75"),
                Map.of("type", "SHORT_TEXT", "prompt", "Usuń niewymierność", "acceptedAnswers", List.of("sqrt(3)+1", "1+sqrt(3)"))
        ));
    }

    private JsonNode saveQuiz(Lesson lesson, Map<String, Object> quiz) throws Exception {
        String body = mockMvc.perform(put("/api/admin/lessons/{id}/quiz", lesson.getId())
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(quiz)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    private void enroll(User student) {
        enrollmentRepository.save(Enrollment.builder()
                .user(student)
                .course(course)
                .enrollmentDate(LocalDateTime.now())
                .build());
    }
}
