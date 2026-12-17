package org.example.fraktalbackend.service;

import lombok.RequiredArgsConstructor;
import org.example.fraktalbackend.dto.chapter.ChapterResponse;
import org.example.fraktalbackend.dto.chapter.CreateChapterRequest;
import org.example.fraktalbackend.dto.chapter.UpdateChapterRequest;
import org.example.fraktalbackend.exception.ResourceNotFoundException;
import org.example.fraktalbackend.model.Chapter;
import org.example.fraktalbackend.model.Course;
import org.example.fraktalbackend.model.Role;
import org.example.fraktalbackend.model.User;
import org.example.fraktalbackend.repository.ChapterRepository;
import org.example.fraktalbackend.repository.CourseRepository;
import org.example.fraktalbackend.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChapterService {
    private final ChapterRepository chapterRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;

    public ChapterResponse createChapter(UUID courseId, CreateChapterRequest request) {
        Course course = findCourseById(courseId);

        Chapter chapter = Chapter.builder()
                .title(request.getTitle())
                .position(request.getPosition())
                .course(course)
                .build();

        return mapToResponse(chapterRepository.save(chapter));
    }

    public List<ChapterResponse> getChaptersByCourse(UUID courseId, String userEmail) {
        Course course = findCourseById(courseId);
        ensureCourseVisible(course, userEmail);

        return chapterRepository.findByCourseIdOrderByPositionAsc(courseId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public ChapterResponse updateChapter(UUID chapterId, UpdateChapterRequest request) {
        Chapter chapter = findChapterById(chapterId);

        chapter.setTitle(request.getTitle());
        chapter.setPosition(request.getPosition());

        return mapToResponse(chapterRepository.save(chapter));
    }

    public void deleteChapter(UUID chapterId) {
        Chapter chapter = findChapterById(chapterId);
        chapterRepository.delete(chapter);
    }

    private Course findCourseById(UUID courseId) {
        return courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
    }

    private Chapter findChapterById(UUID chapterId) {
        return chapterRepository.findById(chapterId)
                .orElseThrow(() -> new ResourceNotFoundException("Chapter not found"));
    }

    private ChapterResponse mapToResponse(Chapter chapter) {
        return new ChapterResponse(
                chapter.getId(),
                chapter.getTitle(),
                chapter.getPosition(),
                chapter.getCourse().getId()
        );
    }

    /**
     * Nieopublikowany kurs widzi tylko admin. Pozostałym odpowiadamy 404, żeby nie zdradzać, że kurs istnieje.
     */
    private void ensureCourseVisible(Course course, String userEmail) {
        if (course.isPublished()) {
            return;
        }

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.getRole() != Role.ROLE_ADMIN) {
            throw new ResourceNotFoundException("Course not found");
        }
    }
}
