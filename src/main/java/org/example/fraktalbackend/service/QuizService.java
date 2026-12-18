package org.example.fraktalbackend.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.fraktalbackend.dto.quiz.AdminQuizOptionRequest;
import org.example.fraktalbackend.dto.quiz.AdminQuizOptionResponse;
import org.example.fraktalbackend.dto.quiz.AdminQuizQuestionRequest;
import org.example.fraktalbackend.dto.quiz.AdminQuizQuestionResponse;
import org.example.fraktalbackend.dto.quiz.AdminQuizRequest;
import org.example.fraktalbackend.dto.quiz.AdminQuizResponse;
import org.example.fraktalbackend.dto.quiz.QuizAnswerRequest;
import org.example.fraktalbackend.dto.quiz.QuizAttemptResultResponse;
import org.example.fraktalbackend.dto.quiz.QuizOptionResponse;
import org.example.fraktalbackend.dto.quiz.QuizQuestionResponse;
import org.example.fraktalbackend.dto.quiz.QuizQuestionResultResponse;
import org.example.fraktalbackend.dto.quiz.QuizResponse;
import org.example.fraktalbackend.dto.quiz.SubmitQuizAttemptRequest;
import org.example.fraktalbackend.exception.InvalidQuizException;
import org.example.fraktalbackend.exception.ResourceNotFoundException;
import org.example.fraktalbackend.model.Lesson;
import org.example.fraktalbackend.model.Quiz;
import org.example.fraktalbackend.model.QuizAttempt;
import org.example.fraktalbackend.model.QuizOption;
import org.example.fraktalbackend.model.QuizQuestion;
import org.example.fraktalbackend.model.QuizQuestionType;
import org.example.fraktalbackend.model.Role;
import org.example.fraktalbackend.model.User;
import org.example.fraktalbackend.repository.LessonRepository;
import org.example.fraktalbackend.repository.QuizAttemptRepository;
import org.example.fraktalbackend.repository.QuizRepository;
import org.example.fraktalbackend.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Quizy pod lekcjami. Dostęp jak do samej lekcji: darmowa lekcja = darmowy quiz,
 * płatna tylko dla osób z dostępem do kursu. Poprawne odpowiedzi uczeń widzi dopiero po wysłaniu.
 */
@Service
@RequiredArgsConstructor
public class QuizService {
    private static final int MAX_QUESTIONS = 100;
    private static final int MAX_OPTIONS = 12;

    private final QuizRepository quizRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final LessonRepository lessonRepository;
    private final UserRepository userRepository;
    private final EnrollmentService enrollmentService;
    private final ObjectMapper objectMapper;

    // ---------- uczeń ----------

    @Transactional(readOnly = true)
    public QuizResponse getLessonQuiz(UUID lessonId, String userEmail) {
        User user = findUser(userEmail);
        Lesson lesson = findLesson(lessonId);
        assertLessonAccess(lesson, user);
        Quiz quiz = quizRepository.findByLessonId(lessonId)
                .filter(found -> !found.getQuestions().isEmpty())
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));
        return toStudentResponse(quiz, user);
    }

    @Transactional
    public QuizAttemptResultResponse submitAttempt(UUID quizId, SubmitQuizAttemptRequest request, String userEmail) {
        User user = findUser(userEmail);
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));
        if (quiz.getLesson() == null) {
            throw new ResourceNotFoundException("Quiz not found");
        }
        assertLessonAccess(quiz.getLesson(), user);

        Map<UUID, QuizQuestion> questions = quiz.getQuestions().stream()
                .collect(Collectors.toMap(QuizQuestion::getId, Function.identity()));
        // Zapisujemy tylko odpowiedzi na zadania z tego quizu, każde zadanie raz.
        Map<UUID, StoredAnswer> answers = new HashMap<>();
        for (QuizAnswerRequest answer : request.answers()) {
            if (questions.containsKey(answer.questionId())) {
                answers.put(answer.questionId(), new StoredAnswer(
                        answer.questionId(),
                        answer.optionIds() == null ? List.of() : answer.optionIds().stream().filter(Objects::nonNull).distinct().toList(),
                        answer.value() == null ? null : truncate(answer.value().strip(), 500)
                ));
            }
        }

        int score = 0;
        for (QuizQuestion question : quiz.getQuestions()) {
            StoredAnswer answer = answers.get(question.getId());
            if (answer != null && QuizGrader.isCorrect(question, answer.optionIds(), answer.value())) {
                score += question.getPoints();
            }
        }

        QuizAttempt attempt = quizAttemptRepository.save(QuizAttempt.builder()
                .quiz(quiz)
                .user(user)
                .score(score)
                .maxScore(quiz.maxScore())
                .answers(writeAnswers(new ArrayList<>(answers.values())))
                .submittedAt(LocalDateTime.now())
                .build());
        return toAttemptResult(quiz, attempt);
    }

    // ---------- admin ----------

    @Transactional(readOnly = true)
    public AdminQuizResponse getAdminQuiz(UUID lessonId) {
        findLesson(lessonId);
        return quizRepository.findByLessonId(lessonId)
                .map(this::toAdminResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));
    }

    /**
     * Zapisuje cały quiz lekcji naraz. Zadania i odpowiedzi z podanym id są aktualizowane (historia podejść
     * uczniów zostaje), nowe są dodawane, a te, których nie ma w żądaniu, usuwane.
     */
    @Transactional
    public AdminQuizResponse saveLessonQuiz(UUID lessonId, AdminQuizRequest request) {
        Lesson lesson = findLesson(lessonId);
        validate(request);

        LocalDateTime now = LocalDateTime.now();
        Quiz quiz = quizRepository.findByLessonId(lessonId)
                .orElseGet(() -> Quiz.builder().lesson(lesson).createdAt(now).build());
        quiz.setTitle(blankToNull(request.title()));
        quiz.setUpdatedAt(now);

        Map<UUID, QuizQuestion> existingQuestions = quiz.getQuestions().stream()
                .collect(Collectors.toMap(QuizQuestion::getId, Function.identity()));
        List<QuizQuestion> questions = new ArrayList<>();
        for (int index = 0; index < request.questions().size(); index++) {
            AdminQuizQuestionRequest source = request.questions().get(index);
            QuizQuestion question = source.id() != null && existingQuestions.containsKey(source.id())
                    ? existingQuestions.get(source.id())
                    : QuizQuestion.builder().quiz(quiz).build();
            question.setPosition(index);
            question.setType(source.type());
            question.setPrompt(source.prompt().strip());
            question.setExplanation(blankToNull(source.explanation()));
            question.setPoints(source.points() == null ? 1 : source.points());
            question.setNumericAnswer(source.type() == QuizQuestionType.NUMERIC ? source.numericAnswer().strip() : null);
            question.setNumericTolerance(source.type() == QuizQuestionType.NUMERIC && source.numericTolerance() != null
                    ? source.numericTolerance().abs()
                    : null);
            replaceOptions(question, source);
            questions.add(question);
        }
        quiz.getQuestions().clear();
        quiz.getQuestions().addAll(questions);

        return toAdminResponse(quizRepository.save(quiz));
    }

    @Transactional
    public void deleteLessonQuiz(UUID lessonId) {
        Quiz quiz = quizRepository.findByLessonId(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));
        quizRepository.delete(quiz);
    }

    private void replaceOptions(QuizQuestion question, AdminQuizQuestionRequest source) {
        Map<UUID, QuizOption> existing = question.getOptions().stream()
                .collect(Collectors.toMap(QuizOption::getId, Function.identity()));
        List<QuizOption> options = new ArrayList<>();

        if (source.type().isChoice()) {
            for (int index = 0; index < source.options().size(); index++) {
                AdminQuizOptionRequest optionSource = source.options().get(index);
                QuizOption option = optionSource.id() != null && existing.containsKey(optionSource.id())
                        ? existing.get(optionSource.id())
                        : QuizOption.builder().question(question).build();
                option.setPosition(index);
                option.setContent(optionSource.content().strip());
                option.setCorrect(optionSource.correct());
                options.add(option);
            }
        } else if (source.type() == QuizQuestionType.SHORT_TEXT) {
            List<String> accepted = cleanAcceptedAnswers(source.acceptedAnswers());
            for (int index = 0; index < accepted.size(); index++) {
                options.add(QuizOption.builder()
                        .question(question)
                        .position(index)
                        .content(accepted.get(index))
                        .correct(true)
                        .build());
            }
        }

        question.getOptions().clear();
        question.getOptions().addAll(options);
    }

    private void validate(AdminQuizRequest request) {
        if (request.questions().size() > MAX_QUESTIONS) {
            throw new InvalidQuizException("Quiz może mieć najwyżej " + MAX_QUESTIONS + " zadań");
        }
        for (int index = 0; index < request.questions().size(); index++) {
            AdminQuizQuestionRequest question = request.questions().get(index);
            String label = "Zadanie " + (index + 1) + ": ";
            switch (question.type()) {
                case SINGLE_CHOICE, MULTIPLE_CHOICE -> {
                    List<AdminQuizOptionRequest> options = question.options() == null ? List.of() : question.options();
                    if (options.size() < 2) {
                        throw new InvalidQuizException(label + "dodaj co najmniej dwie odpowiedzi do wyboru");
                    }
                    if (options.size() > MAX_OPTIONS) {
                        throw new InvalidQuizException(label + "najwyżej " + MAX_OPTIONS + " odpowiedzi");
                    }
                    long correct = options.stream().filter(AdminQuizOptionRequest::correct).count();
                    if (question.type() == QuizQuestionType.SINGLE_CHOICE && correct != 1) {
                        throw new InvalidQuizException(label + "zaznacz dokładnie jedną poprawną odpowiedź");
                    }
                    if (question.type() == QuizQuestionType.MULTIPLE_CHOICE && correct < 1) {
                        throw new InvalidQuizException(label + "zaznacz co najmniej jedną poprawną odpowiedź");
                    }
                }
                case NUMERIC -> {
                    if (QuizGrader.parseNumber(question.numericAnswer()).isEmpty()) {
                        throw new InvalidQuizException(label + "podaj poprawną odpowiedź jako liczbę, np. 2,5 albo 3/4");
                    }
                    if (question.numericAnswer().strip().length() > 64) {
                        throw new InvalidQuizException(label + "odpowiedź liczbowa jest za długa");
                    }
                }
                case SHORT_TEXT -> {
                    if (cleanAcceptedAnswers(question.acceptedAnswers()).isEmpty()) {
                        throw new InvalidQuizException(label + "podaj co najmniej jedną akceptowaną odpowiedź");
                    }
                }
            }
        }
    }

    // ---------- mapowanie ----------

    private QuizResponse toStudentResponse(Quiz quiz, User user) {
        List<QuizQuestionResponse> questions = quiz.getQuestions().stream()
                .map(question -> new QuizQuestionResponse(
                        question.getId(),
                        question.getPosition(),
                        question.getType(),
                        question.getPrompt(),
                        question.getPoints(),
                        question.getType().isChoice()
                                ? question.getOptions().stream()
                                        .map(option -> new QuizOptionResponse(option.getId(), option.getContent()))
                                        .toList()
                                : List.of()
                ))
                .toList();

        QuizAttemptResultResponse lastAttempt = quizAttemptRepository
                .findFirstByQuizIdAndUserIdOrderBySubmittedAtDesc(quiz.getId(), user.getId())
                .map(attempt -> toAttemptResult(quiz, attempt))
                .orElse(null);

        return new QuizResponse(
                quiz.getId(),
                quiz.getLesson() != null ? quiz.getLesson().getId() : null,
                quiz.getTitle(),
                questions,
                quiz.maxScore(),
                quizAttemptRepository.countByQuizIdAndUserId(quiz.getId(), user.getId()),
                quizAttemptRepository.findBestScore(quiz.getId(), user.getId()),
                lastAttempt
        );
    }

    /** Wynik podejścia z poprawnymi odpowiedziami i rozwiązaniami (wg aktualnej treści quizu). */
    private QuizAttemptResultResponse toAttemptResult(Quiz quiz, QuizAttempt attempt) {
        Map<UUID, StoredAnswer> answers = readAnswers(attempt.getAnswers()).stream()
                .collect(Collectors.toMap(StoredAnswer::questionId, Function.identity(), (first, second) -> first));

        List<QuizQuestionResultResponse> results = quiz.getQuestions().stream()
                .map(question -> {
                    StoredAnswer answer = answers.get(question.getId());
                    List<UUID> selected = answer != null ? answer.optionIds() : List.of();
                    String value = answer != null ? answer.value() : null;
                    boolean correct = answer != null && QuizGrader.isCorrect(question, selected, value);
                    return new QuizQuestionResultResponse(
                            question.getId(),
                            correct,
                            correct ? question.getPoints() : 0,
                            question.getPoints(),
                            selected,
                            value,
                            question.getType().isChoice() ? QuizGrader.correctOptionIds(question) : List.of(),
                            displayedCorrectAnswers(question),
                            question.getExplanation()
                    );
                })
                .toList();

        return new QuizAttemptResultResponse(
                attempt.getId(),
                attempt.getScore(),
                attempt.getMaxScore(),
                attempt.getSubmittedAt(),
                results
        );
    }

    private List<String> displayedCorrectAnswers(QuizQuestion question) {
        return switch (question.getType()) {
            case NUMERIC -> List.of(question.getNumericAnswer());
            case SHORT_TEXT -> question.getOptions().stream().map(QuizOption::getContent).toList();
            default -> List.of();
        };
    }

    private AdminQuizResponse toAdminResponse(Quiz quiz) {
        return new AdminQuizResponse(
                quiz.getId(),
                quiz.getLesson() != null ? quiz.getLesson().getId() : null,
                quiz.getTitle(),
                quiz.getUpdatedAt(),
                quiz.getQuestions().stream()
                        .map(question -> new AdminQuizQuestionResponse(
                                question.getId(),
                                question.getPosition(),
                                question.getType(),
                                question.getPrompt(),
                                question.getExplanation(),
                                question.getPoints(),
                                question.getType().isChoice()
                                        ? question.getOptions().stream()
                                                .map(option -> new AdminQuizOptionResponse(option.getId(), option.getContent(), option.isCorrect()))
                                                .toList()
                                        : List.of(),
                                question.getNumericAnswer(),
                                question.getNumericTolerance() != null ? question.getNumericTolerance().stripTrailingZeros() : null,
                                question.getType() == QuizQuestionType.SHORT_TEXT
                                        ? question.getOptions().stream().map(QuizOption::getContent).toList()
                                        : List.of()
                        ))
                        .toList()
        );
    }

    // ---------- pomocnicze ----------

    private void assertLessonAccess(Lesson lesson, User user) {
        boolean admin = user.getRole() == Role.ROLE_ADMIN;
        if (admin) {
            return;
        }
        if (!lesson.getChapter().getCourse().isPublished()) {
            throw new ResourceNotFoundException("Lesson not found");
        }
        if (!lesson.isFree() && !enrollmentService.hasAccess(user.getId(), lesson.getChapter().getCourse().getId())) {
            throw new AccessDeniedException("You do not have access to this lesson");
        }
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Lesson findLesson(UUID lessonId) {
        return lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found"));
    }

    private static List<String> cleanAcceptedAnswers(List<String> answers) {
        if (answers == null) {
            return List.of();
        }
        return answers.stream()
                .filter(Objects::nonNull)
                .map(String::strip)
                .filter(answer -> !answer.isEmpty())
                .distinct()
                .toList();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private String writeAnswers(List<StoredAnswer> answers) {
        try {
            return objectMapper.writeValueAsString(answers);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not store quiz answers", exception);
        }
    }

    private List<StoredAnswer> readAnswers(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (JsonProcessingException exception) {
            return List.of();
        }
    }

    /** Odpowiedź zapisana w quiz_attempts.answers. */
    record StoredAnswer(UUID questionId, List<UUID> optionIds, String value) {
    }
}
