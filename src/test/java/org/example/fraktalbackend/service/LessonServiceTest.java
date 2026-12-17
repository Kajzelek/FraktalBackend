package org.example.fraktalbackend.service;

import org.example.fraktalbackend.dto.lesson.LessonResponse;
import org.example.fraktalbackend.model.Chapter;
import org.example.fraktalbackend.model.Course;
import org.example.fraktalbackend.model.Lesson;
import org.example.fraktalbackend.model.Role;
import org.example.fraktalbackend.model.User;
import org.example.fraktalbackend.repository.ChapterRepository;
import org.example.fraktalbackend.repository.LessonRepository;
import org.example.fraktalbackend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LessonServiceTest {
    private static final String EMAIL = "student@test.pl";

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private ChapterRepository chapterRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EnrollmentService enrollmentService;

    @Mock
    private org.example.fraktalbackend.repository.LessonMaterialRepository lessonMaterialRepository;

    @Mock
    private LessonMaterialService lessonMaterialService;

    @InjectMocks
    private LessonService lessonService;

    private UUID courseId;
    private Chapter chapter;
    private Lesson freeLesson;
    private Lesson paidLesson;

    @BeforeEach
    void setUp() {
        courseId = UUID.randomUUID();
        Course course = Course.builder().id(courseId).title("Matura podstawowa").published(true).build();
        chapter = Chapter.builder().id(UUID.randomUUID()).title("Funkcje").position(0).course(course).build();
        freeLesson = lesson("Wprowadzenie", 0, true);
        paidLesson = lesson("Funkcja liniowa", 1, false);

        when(chapterRepository.findById(chapter.getId())).thenReturn(Optional.of(chapter));
        when(lessonRepository.findByChapterIdOrderByPositionAsc(chapter.getId()))
                .thenReturn(List.of(freeLesson, paidLesson));
    }

    @Test
    void studentWithoutPurchaseDoesNotGetLinksToPaidLessons() {
        User student = user(Role.ROLE_STUDENT);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(student));
        when(enrollmentService.hasAccess(student.getId(), courseId)).thenReturn(false);

        List<LessonResponse> lessons = lessonService.getLessonsByChapter(chapter.getId(), EMAIL);

        LessonResponse free = lessons.get(0);
        assertThat(free.getVideoUrl()).isEqualTo(freeLesson.getVideoUrl());
        assertThat(free.getPdfUrl()).isEqualTo(freeLesson.getPdfUrl());

        LessonResponse paid = lessons.get(1);
        assertThat(paid.getTitle()).isEqualTo("Funkcja liniowa");
        assertThat(paid.isFree()).isFalse();
        assertThat(paid.getVideoUrl()).isNull();
        assertThat(paid.getPdfUrl()).isNull();
    }

    @Test
    void studentWithPurchaseGetsAllLinks() {
        User student = user(Role.ROLE_STUDENT);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(student));
        when(enrollmentService.hasAccess(student.getId(), courseId)).thenReturn(true);

        List<LessonResponse> lessons = lessonService.getLessonsByChapter(chapter.getId(), EMAIL);

        assertThat(lessons.get(1).getVideoUrl()).isEqualTo(paidLesson.getVideoUrl());
        assertThat(lessons.get(1).getPdfUrl()).isEqualTo(paidLesson.getPdfUrl());
    }

    @Test
    void adminGetsAllLinksWithoutPurchase() {
        User admin = user(Role.ROLE_ADMIN);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(admin));

        List<LessonResponse> lessons = lessonService.getLessonsByChapter(chapter.getId(), EMAIL);

        assertThat(lessons.get(1).getVideoUrl()).isEqualTo(paidLesson.getVideoUrl());
        assertThat(lessons.get(1).getPdfUrl()).isEqualTo(paidLesson.getPdfUrl());
        verify(enrollmentService, never()).hasAccess(any(), any());
    }

    private Lesson lesson(String title, int position, boolean free) {
        String slug = title.toLowerCase().replace(' ', '-');
        return Lesson.builder()
                .id(UUID.randomUUID())
                .title(title)
                .position(position)
                .isFree(free)
                .videoUrl("https://example.com/videos/" + slug + ".mp4")
                .pdfUrl("https://example.com/pdf/" + slug + ".pdf")
                .chapter(chapter)
                .build();
    }

    private User user(Role role) {
        return User.builder().id(UUID.randomUUID()).email(EMAIL).role(role).build();
    }
}
