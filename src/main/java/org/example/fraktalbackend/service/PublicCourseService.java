package org.example.fraktalbackend.service;

import lombok.RequiredArgsConstructor;
import org.example.fraktalbackend.dto.publiccourse.PublicChapterResponse;
import org.example.fraktalbackend.dto.publiccourse.PublicCourseDetailResponse;
import org.example.fraktalbackend.dto.publiccourse.PublicCourseSummaryResponse;
import org.example.fraktalbackend.dto.publiccourse.PublicLessonResponse;
import org.example.fraktalbackend.exception.ResourceNotFoundException;
import org.example.fraktalbackend.model.Chapter;
import org.example.fraktalbackend.model.Course;
import org.example.fraktalbackend.model.Lesson;
import org.example.fraktalbackend.repository.ChapterRepository;
import org.example.fraktalbackend.repository.CourseRepository;
import org.example.fraktalbackend.repository.LessonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Dane dla odwiedzających bez konta: tylko opublikowane kursy i ich program,
 * bez linków do materiałów.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublicCourseService {
    private final CourseRepository courseRepository;
    private final ChapterRepository chapterRepository;
    private final LessonRepository lessonRepository;

    public List<PublicCourseSummaryResponse> getPublishedCourses() {
        return courseRepository.findByPublishedTrue()
                .stream()
                .sorted(Comparator.comparing(Course::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(course -> toSummary(course, lessonRepository.findByChapterCourseIdOrderByChapterPositionAscPositionAsc(course.getId())))
                .toList();
    }

    public PublicCourseDetailResponse getPublishedCourse(UUID courseId) {
        Course course = courseRepository.findById(courseId)
                .filter(Course::isPublished)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));

        List<Lesson> lessons = lessonRepository.findByChapterCourseIdOrderByChapterPositionAscPositionAsc(courseId);
        List<PublicChapterResponse> chapters = chapterRepository.findByCourseIdOrderByPositionAsc(courseId)
                .stream()
                .map(chapter -> toChapter(chapter, lessons))
                .toList();

        return new PublicCourseDetailResponse(toSummary(course, lessons), chapters);
    }

    private PublicCourseSummaryResponse toSummary(Course course, List<Lesson> lessons) {
        int chaptersCount = chapterRepository.findByCourseIdOrderByPositionAsc(course.getId()).size();
        int totalDuration = lessons.stream()
                .map(Lesson::getDurationMinutes)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();
        List<Lesson> freeLessons = lessons.stream().filter(Lesson::isFree).toList();

        return new PublicCourseSummaryResponse(
                course.getId(),
                course.getTitle(),
                course.getDescription(),
                course.getCategory(),
                course.getThumbnailUrl(),
                course.getPrice(),
                chaptersCount,
                lessons.size(),
                totalDuration,
                freeLessons.size(),
                freeLessons.isEmpty() ? null : freeLessons.get(0).getId()
        );
    }

    private PublicChapterResponse toChapter(Chapter chapter, List<Lesson> courseLessons) {
        List<PublicLessonResponse> lessons = courseLessons.stream()
                .filter(lesson -> lesson.getChapter().getId().equals(chapter.getId()))
                .map(lesson -> new PublicLessonResponse(
                        lesson.getId(),
                        lesson.getTitle(),
                        lesson.getDescription(),
                        lesson.getPosition(),
                        lesson.isFree(),
                        lesson.getDurationMinutes()
                ))
                .toList();

        return new PublicChapterResponse(chapter.getId(), chapter.getTitle(), chapter.getPosition(), lessons);
    }
}
