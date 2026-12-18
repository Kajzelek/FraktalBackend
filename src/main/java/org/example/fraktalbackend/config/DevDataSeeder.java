package org.example.fraktalbackend.config;

import lombok.RequiredArgsConstructor;
import org.example.fraktalbackend.model.Chapter;
import org.example.fraktalbackend.model.Course;
import org.example.fraktalbackend.model.Enrollment;
import org.example.fraktalbackend.model.Lesson;
import org.example.fraktalbackend.model.LessonMaterial;
import org.example.fraktalbackend.model.LessonMaterialProvider;
import org.example.fraktalbackend.model.LessonMaterialStatus;
import org.example.fraktalbackend.model.LessonMaterialType;
import org.example.fraktalbackend.model.User;
import org.example.fraktalbackend.repository.ChapterRepository;
import org.example.fraktalbackend.repository.CourseRepository;
import org.example.fraktalbackend.repository.EnrollmentRepository;
import org.example.fraktalbackend.repository.LessonMaterialRepository;
import org.example.fraktalbackend.repository.LessonRepository;
import org.example.fraktalbackend.repository.QuizRepository;
import org.example.fraktalbackend.repository.UserRepository;
import org.example.fraktalbackend.service.QuizService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevDataSeeder implements CommandLineRunner {
    private static final String BASIC_COURSE_TITLE = "Matura podstawowa";

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final ChapterRepository chapterRepository;
    private final LessonRepository lessonRepository;
    private final LessonMaterialRepository lessonMaterialRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final QuizRepository quizRepository;
    private final QuizService quizService;

    @Override
    public void run(String... args) {
        User admin = createUserIfMissing(DevAccounts.ADMIN);
        User student = createUserIfMissing(DevAccounts.STUDENT);
        for (DevAccounts.DevAccount account : DevAccounts.all()) {
            createUserIfMissing(account);
        }

        for (DevSampleCourses.CourseSeed seed : DevSampleCourses.all()) {
            Course course = createCourseIfMissing(seed, admin);
            // Testowy student ma kupiony kurs podstawowy; rozszerzony zostaje do przetestowania zakupu.
            if (BASIC_COURSE_TITLE.equals(seed.title())) {
                grantAccessIfMissing(student, course);
            }
        }

        createSampleQuizzesIfMissing();
    }

    /**
     * Quizy z {@link DevSampleQuizzes}. Dodajemy je też do kursów utworzonych wcześniej, ale tylko do lekcji,
     * które jeszcze nie mają quizu, więc quizy zmienione w panelu admina zostają nietknięte.
     */
    private void createSampleQuizzesIfMissing() {
        for (DevSampleQuizzes.QuizSeed seed : DevSampleQuizzes.all()) {
            courseRepository.findByTitle(seed.courseTitle())
                    .flatMap(course -> lessonRepository.findByChapterCourseIdOrderByChapterPositionAscPositionAsc(course.getId())
                            .stream()
                            .filter(lesson -> seed.lessonTitle().equals(lesson.getTitle()))
                            .findFirst())
                    .filter(lesson -> quizRepository.findByLessonId(lesson.getId()).isEmpty())
                    .ifPresent(lesson -> quizService.saveLessonQuiz(lesson.getId(), seed.quiz()));
        }
    }

    private User createUserIfMissing(DevAccounts.DevAccount account) {
        return userRepository.findByEmail(account.email())
                .orElseGet(() -> userRepository.save(User.builder()
                        .firstName(account.firstName())
                        .lastName(account.lastName())
                        .nickname(account.nickname())
                        .username(account.email())
                        .email(account.email())
                        .password(passwordEncoder.encode(account.password()))
                        .role(account.role())
                        .createdAt(LocalDateTime.now())
                        .build()));
    }

    /**
     * Kursy z {@link DevSampleCourses}. Kurs o danym tytule tworzymy tylko wtedy, gdy go jeszcze nie ma,
     * więc istniejąca baza (i zmiany zrobione w panelu admina) zostaje nietknięta.
     */
    private Course createCourseIfMissing(DevSampleCourses.CourseSeed seed, User admin) {
        return courseRepository.findByTitle(seed.title())
                .orElseGet(() -> {
                    Course course = courseRepository.save(Course.builder()
                            .title(seed.title())
                            .description(seed.description())
                            .category(seed.category())
                            .price(seed.price())
                            .published(true)
                            .instructor(admin)
                            .createdAt(LocalDateTime.now())
                            .build());

                    createCourseStructure(course, seed);
                    return course;
                });
    }

    private void createCourseStructure(Course course, DevSampleCourses.CourseSeed seed) {
        for (int chapterIndex = 0; chapterIndex < seed.chapters().size(); chapterIndex++) {
            DevSampleCourses.ChapterSeed chapterSeed = seed.chapters().get(chapterIndex);
            Chapter chapter = chapterRepository.save(Chapter.builder()
                    .course(course)
                    .title(chapterSeed.title())
                    .position(chapterIndex)
                    .build());

            for (int lessonIndex = 0; lessonIndex < chapterSeed.lessons().size(); lessonIndex++) {
                DevSampleCourses.LessonSeed lessonSeed = chapterSeed.lessons().get(lessonIndex);
                Lesson lesson = lessonRepository.save(Lesson.builder()
                        .chapter(chapter)
                        .title(lessonSeed.title())
                        .description(lessonSeed.description())
                        .position(lessonIndex)
                        .isFree(lessonSeed.free())
                        .durationMinutes(lessonSeed.durationMinutes())
                        .build());

                lessonMaterialRepository.save(LessonMaterial.builder()
                        .lesson(lesson)
                        .title("Wideo lekcji")
                        .type(LessonMaterialType.VIDEO)
                        .url(DevSampleCourses.SAMPLE_VIDEO_URL)
                        .provider(LessonMaterialProvider.EXTERNAL_URL)
                        .durationSeconds(lessonSeed.durationMinutes() * 60)
                        .status(LessonMaterialStatus.READY)
                        .position(0)
                        .build());
            }
        }
    }

    private void grantAccessIfMissing(User student, Course course) {
        if (!enrollmentRepository.existsByUserIdAndCourseId(student.getId(), course.getId())) {
            enrollmentRepository.save(Enrollment.builder()
                    .user(student)
                    .course(course)
                    .enrollmentDate(LocalDateTime.now())
                    .build());
        }
    }
}
