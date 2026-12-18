package org.example.fraktalbackend.service;

import lombok.RequiredArgsConstructor;
import org.example.fraktalbackend.dto.lesson.CreateLessonRequest;
import org.example.fraktalbackend.dto.lesson.LessonPlayerResponse;
import org.example.fraktalbackend.dto.lesson.LessonResponse;
import org.example.fraktalbackend.dto.lesson.UpdateLessonRequest;
import org.example.fraktalbackend.dto.lessonmaterial.LessonMaterialResponse;
import org.example.fraktalbackend.exception.ResourceNotFoundException;
import org.example.fraktalbackend.model.Chapter;
import org.example.fraktalbackend.model.Lesson;
import org.example.fraktalbackend.model.LessonMaterial;
import org.example.fraktalbackend.model.LessonMaterialProvider;
import org.example.fraktalbackend.model.LessonMaterialType;
import org.example.fraktalbackend.model.LessonProgress;
import org.example.fraktalbackend.model.Role;
import org.example.fraktalbackend.model.User;
import org.example.fraktalbackend.repository.ChapterRepository;
import org.example.fraktalbackend.repository.LessonMaterialRepository;
import org.example.fraktalbackend.repository.LessonProgressRepository;
import org.example.fraktalbackend.repository.LessonRepository;
import org.example.fraktalbackend.repository.QuizRepository;
import org.example.fraktalbackend.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LessonService {
    private final LessonRepository lessonRepository;
    private final ChapterRepository chapterRepository;
    private final LessonMaterialRepository lessonMaterialRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final UserRepository userRepository;
    private final EnrollmentService enrollmentService;
    private final LessonMaterialService lessonMaterialService;
    private final QuizRepository quizRepository;

    public LessonResponse createLesson(UUID chapterId, CreateLessonRequest request) {
        Chapter chapter = findChapterById(chapterId);

        Lesson lesson = Lesson.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .position(request.getPosition())
                .videoUrl(request.getVideoUrl())
                .pdfUrl(request.getPdfUrl())
                .isFree(request.getFree())
                .durationMinutes(request.getDurationMinutes())
                .chapter(chapter)
                .build();

        Lesson saved = lessonRepository.save(lesson);
        applyVideoChoice(saved, request.getVideoProvider(), request.getVideoAssetId());
        return mapToResponse(saved);
    }

    public List<LessonResponse> getLessonsByChapter(UUID chapterId, String userEmail) {
        Chapter chapter = findChapterById(chapterId);
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        boolean admin = user.getRole() == Role.ROLE_ADMIN;
        if (!chapter.getCourse().isPublished() && !admin) {
            throw new ResourceNotFoundException("Chapter not found");
        }

        boolean hasAccess = admin || enrollmentService.hasAccess(user.getId(), chapter.getCourse().getId());

        return lessonRepository.findByChapterIdOrderByPositionAsc(chapterId)
                .stream()
                .map(lesson -> hasAccess || lesson.isFree()
                        ? mapToResponse(lesson)
                        : mapToResponseWithoutContentLinks(lesson))
                .toList();
    }

    public LessonResponse updateLesson(UUID lessonId, UpdateLessonRequest request) {
        Lesson lesson = findLessonById(lessonId);

        lesson.setTitle(request.getTitle());
        lesson.setDescription(request.getDescription());
        lesson.setPosition(request.getPosition());
        lesson.setVideoUrl(request.getVideoUrl());
        lesson.setPdfUrl(request.getPdfUrl());
        lesson.setFree(request.getFree());
        lesson.setDurationMinutes(request.getDurationMinutes());

        Lesson saved = lessonRepository.save(lesson);
        applyVideoChoice(saved, request.getVideoProvider(), request.getVideoAssetId());
        return mapToResponse(saved);
    }

    public void deleteLesson(UUID lessonId) {
        Lesson lesson = findLessonById(lessonId);
        lessonRepository.delete(lesson);
    }

    public LessonPlayerResponse getLessonPlayerData(UUID lessonId, String userEmail) {
        Lesson lesson = findLessonById(lessonId);
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        UUID courseId = lesson.getChapter().getCourse().getId();
        boolean admin = user.getRole() == Role.ROLE_ADMIN;
        boolean hasAccess = enrollmentService.hasAccess(user.getId(), courseId);

        if (!lesson.isFree() && !admin && !hasAccess) {
            throw new AccessDeniedException("You do not have access to this lesson");
        }

        LessonNavigation navigation = getLessonNavigation(courseId, lesson.getId());
        List<LessonMaterialResponse> materials = lessonMaterialService.getPlayableMaterials(lesson.getId());
        LessonProgress progress = lessonProgressRepository.findByUserIdAndLessonId(user.getId(), lesson.getId())
                .orElse(null);
        boolean completed = progress != null && progress.isCompleted();

        return new LessonPlayerResponse(
                lesson.getId(),
                lesson.getTitle(),
                lesson.getDescription(),
                lesson.getVideoUrl(),
                lesson.getPdfUrl(),
                lesson.getDurationMinutes(),
                lesson.isFree(),
                lesson.getChapter().getId(),
                courseId,
                navigation.previousLessonId(),
                navigation.nextLessonId(),
                completed,
                completed ? progress.getCompletedAt() : null,
                findPrimaryMaterial(materials, LessonMaterialType.VIDEO),
                findPrimaryMaterial(materials, LessonMaterialType.PDF),
                materials,
                quizRepository.existsByLessonIdAndQuestionsIsNotEmpty(lesson.getId())
        );
    }

    private Chapter findChapterById(UUID chapterId) {
        return chapterRepository.findById(chapterId)
                .orElseThrow(() -> new ResourceNotFoundException("Chapter not found"));
    }

    private Lesson findLessonById(UUID lessonId) {
        return lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found"));
    }

    private void applyVideoChoice(Lesson lesson, LessonMaterialProvider provider, String videoAssetId) {
        if (provider == LessonMaterialProvider.CLOUDFLARE_STREAM) {
            // Film z Cloudflare odtwarzamy przez podpisany link, więc zwykły link w lekcji nie jest potrzebny.
            lesson.setVideoUrl(null);
        }
        lessonMaterialService.applyLessonVideoChoice(lesson, provider, videoAssetId);
    }

    private LessonResponse mapToResponse(Lesson lesson) {
        LessonMaterial video = lessonMaterialRepository
                .findFirstByLessonIdAndTypeOrderByPositionAsc(lesson.getId(), LessonMaterialType.VIDEO)
                .orElse(null);
        return new LessonResponse(
                lesson.getId(),
                lesson.getTitle(),
                lesson.getDescription(),
                lesson.getPosition(),
                lesson.getVideoUrl(),
                lesson.getPdfUrl(),
                lesson.isFree(),
                lesson.getDurationMinutes(),
                lesson.getChapter().getId(),
                video != null ? video.getProvider() : (lesson.getVideoUrl() != null ? LessonMaterialProvider.EXTERNAL_URL : null),
                video != null ? video.getProviderAssetId() : null,
                video != null ? video.getStatus() : null
        );
    }

    private LessonResponse mapToResponseWithoutContentLinks(Lesson lesson) {
        LessonResponse response = mapToResponse(lesson);
        response.setVideoUrl(null);
        response.setPdfUrl(null);
        response.setVideoAssetId(null);
        return response;
    }

    private LessonMaterialResponse findPrimaryMaterial(List<LessonMaterialResponse> materials, LessonMaterialType type) {
        return materials.stream()
                .filter(material -> material.getType() == type)
                .findFirst()
                .orElse(null);
    }

    private LessonNavigation getLessonNavigation(UUID courseId, UUID currentLessonId) {
        List<Lesson> courseLessons = lessonRepository.findByChapterCourseIdOrderByChapterPositionAscPositionAsc(courseId);

        for (int i = 0; i < courseLessons.size(); i++) {
            if (courseLessons.get(i).getId().equals(currentLessonId)) {
                UUID previousLessonId = i > 0 ? courseLessons.get(i - 1).getId() : null;
                UUID nextLessonId = i < courseLessons.size() - 1 ? courseLessons.get(i + 1).getId() : null;

                return new LessonNavigation(previousLessonId, nextLessonId);
            }
        }

        return new LessonNavigation(null, null);
    }

    private record LessonNavigation(UUID previousLessonId, UUID nextLessonId) {
    }
}
