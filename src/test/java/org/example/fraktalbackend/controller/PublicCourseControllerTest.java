package org.example.fraktalbackend.controller;

import org.example.fraktalbackend.model.Chapter;
import org.example.fraktalbackend.model.Course;
import org.example.fraktalbackend.model.Lesson;
import org.example.fraktalbackend.model.Role;
import org.example.fraktalbackend.model.User;
import org.example.fraktalbackend.repository.ChapterRepository;
import org.example.fraktalbackend.repository.LessonRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Publiczny katalog: dostępny bez logowania, pokazuje tylko opublikowane kursy i nie zdradza linków do materiałów.
 */
@SpringBootTest
class PublicCourseControllerTest extends PaymentIntegrationTestBase {

    @Autowired
    private ChapterRepository chapterRepository;

    @Autowired
    private LessonRepository lessonRepository;

    @Test
    void anonymousVisitorSeesPublishedCourseWithProgramButNoLinks() throws Exception {
        Course course = createCourse(true);
        Chapter chapter = createChapter(course);
        Lesson freeLesson = createLesson(chapter, 0, true, 12);
        createLesson(chapter, 1, false, 20);

        String body = mockMvc.perform(get("/api/public/courses/{courseId}", course.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.course.title").value(course.getTitle()))
                .andExpect(jsonPath("$.course.lessonsCount").value(2))
                .andExpect(jsonPath("$.course.chaptersCount").value(1))
                .andExpect(jsonPath("$.course.totalDurationMinutes").value(32))
                .andExpect(jsonPath("$.course.freeLessonsCount").value(1))
                .andExpect(jsonPath("$.course.firstFreeLessonId").value(freeLesson.getId().toString()))
                .andExpect(jsonPath("$.chapters[0].lessons.length()").value(2))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body).doesNotContain("secret-video").doesNotContain("secret-pdf");
    }

    @Test
    void anonymousCatalogListsOnlyPublishedCourses() throws Exception {
        Course published = createCourse(true);
        Course hidden = createCourse(false);

        String body = mockMvc.perform(get("/api/public/courses"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body).contains(published.getId().toString()).doesNotContain(hidden.getId().toString());
    }

    @Test
    void unpublishedCourseIsNotFoundPublicly() throws Exception {
        Course hidden = createCourse(false);

        mockMvc.perform(get("/api/public/courses/{courseId}", hidden.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void studentCannotListChaptersOrLessonsOfUnpublishedCourse() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);
        Course hidden = createCourse(false);
        Chapter chapter = createChapter(hidden);
        createLesson(chapter, 0, false, 10);

        mockMvc.perform(get("/api/courses/{courseId}/chapters", hidden.getId())
                        .header("Authorization", bearer(student)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/chapters/{chapterId}/lessons", chapter.getId())
                        .header("Authorization", bearer(student)))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminCanListChaptersOfUnpublishedCourse() throws Exception {
        User admin = createUser(Role.ROLE_ADMIN);
        Course hidden = createCourse(false);
        createChapter(hidden);

        mockMvc.perform(get("/api/courses/{courseId}/chapters", hidden.getId())
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    private Course createCourse(boolean published) {
        return courseRepository.save(Course.builder()
                .title("Kurs " + UUID.randomUUID())
                .price(new BigDecimal("299.00"))
                .published(published)
                .instructor(createUser(Role.ROLE_ADMIN))
                .createdAt(LocalDateTime.now())
                .build());
    }

    private Chapter createChapter(Course course) {
        return chapterRepository.save(Chapter.builder()
                .title("Funkcje")
                .position(0)
                .course(course)
                .build());
    }

    private Lesson createLesson(Chapter chapter, int position, boolean free, int minutes) {
        return lessonRepository.save(Lesson.builder()
                .title("Lekcja " + position)
                .position(position)
                .isFree(free)
                .durationMinutes(minutes)
                .videoUrl("https://example.com/secret-video-" + position)
                .pdfUrl("https://example.com/secret-pdf-" + position)
                .chapter(chapter)
                .build());
    }
}
