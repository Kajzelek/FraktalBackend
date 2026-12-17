package org.example.fraktalbackend.service;

import lombok.RequiredArgsConstructor;
import org.example.fraktalbackend.dto.lessonmaterial.CreateLessonMaterialRequest;
import org.example.fraktalbackend.dto.lessonmaterial.LessonMaterialResponse;
import org.example.fraktalbackend.dto.lessonmaterial.SetLessonPdfRequest;
import org.example.fraktalbackend.dto.lessonmaterial.SetLessonVideoRequest;
import org.example.fraktalbackend.dto.lessonmaterial.UpdateLessonMaterialRequest;
import org.example.fraktalbackend.exception.InvalidLessonMaterialException;
import org.example.fraktalbackend.exception.ResourceNotFoundException;
import org.example.fraktalbackend.model.Lesson;
import org.example.fraktalbackend.model.LessonMaterial;
import org.example.fraktalbackend.model.LessonMaterialProvider;
import org.example.fraktalbackend.model.LessonMaterialStatus;
import org.example.fraktalbackend.model.LessonMaterialType;
import org.example.fraktalbackend.model.Role;
import org.example.fraktalbackend.model.User;
import org.example.fraktalbackend.repository.LessonMaterialRepository;
import org.example.fraktalbackend.repository.LessonRepository;
import org.example.fraktalbackend.repository.UserRepository;
import org.example.fraktalbackend.video.CloudflareStreamService;
import org.example.fraktalbackend.video.CloudflareVideoInfo;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LessonMaterialService {
    private final LessonMaterialRepository lessonMaterialRepository;
    private final LessonRepository lessonRepository;
    private final UserRepository userRepository;
    private final EnrollmentService enrollmentService;
    private final CloudflareStreamService cloudflareStreamService;

    public List<LessonMaterialResponse> getLessonMaterials(UUID lessonId, String userEmail) {
        Lesson lesson = findLessonById(lessonId);
        ensureUserCanAccessLesson(lesson, userEmail);

        return getPlayableMaterials(lessonId);
    }

    /**
     * Materiały lekcji gotowe do wyświetlenia uczniowi: filmy z Cloudflare dostają podpisany, krótko ważny
     * adres odtwarzacza. Wywoływać tylko po sprawdzeniu, że użytkownik ma dostęp do lekcji.
     */
    public List<LessonMaterialResponse> getPlayableMaterials(UUID lessonId) {
        return lessonMaterialRepository.findByLessonIdOrderByPositionAsc(lessonId)
                .stream()
                .map(this::refreshCloudflareStatusIfPending)
                .map(this::toPlayableResponse)
                .toList();
    }

    /**
     * Ustawia wideo lekcji z formularza lekcji. {@code null} = bez zmian (starsze wywołania API),
     * EXTERNAL_URL = wideo z pola videoUrl lekcji (usuwa podpięte wideo z Cloudflare),
     * CLOUDFLARE_STREAM = podpina film o podanym ID.
     */
    public void applyLessonVideoChoice(Lesson lesson, LessonMaterialProvider provider, String videoAssetId) {
        if (provider == null) {
            return;
        }

        if (provider == LessonMaterialProvider.CLOUDFLARE_STREAM) {
            SetLessonVideoRequest request = new SetLessonVideoRequest();
            request.setProvider(LessonMaterialProvider.CLOUDFLARE_STREAM);
            request.setProviderAssetId(videoAssetId);
            upsertLessonVideo(lesson.getId(), request);
            return;
        }

        lessonMaterialRepository.findFirstByLessonIdAndTypeOrderByPositionAsc(lesson.getId(), LessonMaterialType.VIDEO)
                .filter(material -> material.getProvider() == LessonMaterialProvider.CLOUDFLARE_STREAM)
                .ifPresent(lessonMaterialRepository::delete);
    }

    public LessonMaterialResponse createLessonMaterial(UUID lessonId, CreateLessonMaterialRequest request) {
        Lesson lesson = findLessonById(lessonId);
        LessonMaterialProvider provider = resolveProvider(request.getProvider());
        validateStorageFields(provider, request.getUrl(), request.getProviderAssetId());

        LessonMaterial material = LessonMaterial.builder()
                .lesson(lesson)
                .title(request.getTitle())
                .type(request.getType())
                .position(request.getPosition())
                .build();
        applyStorage(material, provider, request.getUrl(), request.getProviderAssetId(),
                request.getDurationSeconds(), request.getThumbnailUrl(), resolveStatus(request.getStatus()));

        return toResponse(lessonMaterialRepository.save(material));
    }

    public LessonMaterialResponse updateLessonMaterial(UUID materialId, UpdateLessonMaterialRequest request) {
        LessonMaterial material = findMaterialById(materialId);
        LessonMaterialProvider provider = resolveProvider(request.getProvider());
        validateStorageFields(provider, request.getUrl(), request.getProviderAssetId());

        material.setTitle(request.getTitle());
        material.setType(request.getType());
        material.setPosition(request.getPosition());
        applyStorage(material, provider, request.getUrl(), request.getProviderAssetId(),
                request.getDurationSeconds(), request.getThumbnailUrl(), resolveStatus(request.getStatus()));

        return toResponse(lessonMaterialRepository.save(material));
    }

    public LessonMaterialResponse upsertLessonVideo(UUID lessonId, SetLessonVideoRequest request) {
        Lesson lesson = findLessonById(lessonId);
        LessonMaterialProvider provider = resolveProvider(request.getProvider());
        validateStorageFields(provider, request.getUrl(), request.getProviderAssetId());

        LessonMaterial material = lessonMaterialRepository
                .findFirstByLessonIdAndTypeOrderByPositionAsc(lessonId, LessonMaterialType.VIDEO)
                .orElseGet(() -> LessonMaterial.builder()
                        .lesson(lesson)
                        .title("Wideo lekcji")
                        .type(LessonMaterialType.VIDEO)
                        .position(0)
                        .build());

        material.setTitle("Wideo lekcji");
        material.setType(LessonMaterialType.VIDEO);
        material.setPosition(0);
        applyStorage(material, provider, request.getUrl(), request.getProviderAssetId(),
                request.getDurationSeconds(), request.getThumbnailUrl(), resolveStatus(request.getStatus()));

        lesson.setVideoUrl(material.getUrl());
        if (material.getDurationSeconds() != null) {
            lesson.setDurationMinutes((int) Math.ceil(material.getDurationSeconds() / 60.0));
        }
        lessonRepository.save(lesson);

        return toResponse(lessonMaterialRepository.save(material));
    }

    public LessonMaterialResponse upsertLessonPdf(UUID lessonId, SetLessonPdfRequest request) {
        Lesson lesson = findLessonById(lessonId);

        LessonMaterial material = lessonMaterialRepository
                .findFirstByLessonIdAndTypeOrderByPositionAsc(lessonId, LessonMaterialType.PDF)
                .orElseGet(() -> LessonMaterial.builder()
                        .lesson(lesson)
                        .type(LessonMaterialType.PDF)
                        .build());

        material.setTitle(resolvePdfTitle(request.getTitle()));
        material.setType(LessonMaterialType.PDF);
        material.setUrl(request.getUrl());
        material.setProvider(LessonMaterialProvider.EXTERNAL_URL);
        material.setProviderAssetId(null);
        material.setDurationSeconds(null);
        material.setThumbnailUrl(null);
        material.setStatus(LessonMaterialStatus.READY);
        material.setPosition(request.getPosition() == null ? 1 : request.getPosition());

        lesson.setPdfUrl(request.getUrl());
        lessonRepository.save(lesson);

        return toResponse(lessonMaterialRepository.save(material));
    }

    public void deleteLessonMaterial(UUID materialId) {
        LessonMaterial material = findMaterialById(materialId);
        lessonMaterialRepository.delete(material);
    }

    private void ensureUserCanAccessLesson(Lesson lesson, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        UUID courseId = lesson.getChapter().getCourse().getId();
        boolean admin = user.getRole() == Role.ROLE_ADMIN;
        boolean hasAccess = enrollmentService.hasAccess(user.getId(), courseId);

        if (!lesson.isFree() && !admin && !hasAccess) {
            throw new AccessDeniedException("You do not have access to this lesson");
        }
    }

    private Lesson findLessonById(UUID lessonId) {
        return lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found"));
    }

    private LessonMaterial findMaterialById(UUID materialId) {
        return lessonMaterialRepository.findById(materialId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson material not found"));
    }

    /**
     * Zapisuje, skąd pochodzi materiał. Dla Cloudflare: ID jest wyciągane z wklejonego tekstu,
     * film jest sprawdzany w Cloudflare (gdy jest token API) i dostaje wymóg podpisanych linków,
     * a pole url zostaje puste, bo adres odtwarzacza generujemy przy każdym otwarciu lekcji.
     */
    private void applyStorage(
            LessonMaterial material,
            LessonMaterialProvider provider,
            String url,
            String providerAssetId,
            Integer durationSeconds,
            String thumbnailUrl,
            LessonMaterialStatus status
    ) {
        material.setProvider(provider);

        if (provider == LessonMaterialProvider.CLOUDFLARE_STREAM) {
            String videoId = cloudflareStreamService.normalizeVideoId(providerAssetId);
            CloudflareVideoInfo info = cloudflareStreamService.prepareVideo(videoId).orElse(null);
            material.setProviderAssetId(videoId);
            material.setUrl(null);
            material.setThumbnailUrl(null);
            material.setStatus(info != null ? info.status() : LessonMaterialStatus.READY);
            material.setDurationSeconds(info != null && info.durationSeconds() != null
                    ? info.durationSeconds()
                    : durationSeconds);
            return;
        }

        material.setUrl(url);
        material.setProviderAssetId(StringUtils.hasText(providerAssetId) ? providerAssetId : null);
        material.setDurationSeconds(durationSeconds);
        material.setThumbnailUrl(thumbnailUrl);
        material.setStatus(status);
    }

    /** Film świeżo wgrany do Cloudflare przetwarza się kilka minut: dopytujemy o stan, dopóki nie jest gotowy. */
    private LessonMaterial refreshCloudflareStatusIfPending(LessonMaterial material) {
        if (material.getProvider() != LessonMaterialProvider.CLOUDFLARE_STREAM
                || material.getStatus() == LessonMaterialStatus.READY
                || !cloudflareStreamService.isApiConfigured()) {
            return material;
        }

        try {
            cloudflareStreamService.fetchVideoInfo(material.getProviderAssetId()).ifPresent(info -> {
                material.setStatus(info.status());
                if (info.durationSeconds() != null) {
                    material.setDurationSeconds(info.durationSeconds());
                }
                lessonMaterialRepository.save(material);
            });
        } catch (RuntimeException exception) {
            // Lekcja ma się otworzyć nawet przy chwilowym problemie z Cloudflare; zostaje poprzedni stan.
        }
        return material;
    }

    private LessonMaterialResponse toPlayableResponse(LessonMaterial material) {
        LessonMaterialResponse response = toResponse(material);
        if (material.getProvider() == LessonMaterialProvider.CLOUDFLARE_STREAM
                && material.getStatus() == LessonMaterialStatus.READY) {
            response.setUrl(cloudflareStreamService.signedPlayerUrl(material.getProviderAssetId()).orElse(null));
        }
        return response;
    }

    public LessonMaterialResponse toResponse(LessonMaterial material) {
        return new LessonMaterialResponse(
                material.getId(),
                material.getLesson().getId(),
                material.getTitle(),
                material.getType(),
                material.getUrl(),
                material.getProvider(),
                material.getProviderAssetId(),
                material.getDurationSeconds(),
                material.getThumbnailUrl(),
                material.getStatus(),
                material.getPosition()
        );
    }

    private LessonMaterialProvider resolveProvider(LessonMaterialProvider provider) {
        return provider == null ? LessonMaterialProvider.EXTERNAL_URL : provider;
    }

    private LessonMaterialStatus resolveStatus(LessonMaterialStatus status) {
        return status == null ? LessonMaterialStatus.READY : status;
    }

    private String resolvePdfTitle(String title) {
        return StringUtils.hasText(title) ? title : "Notatka PDF";
    }

    private void validateStorageFields(LessonMaterialProvider provider, String url, String providerAssetId) {
        if (provider == LessonMaterialProvider.EXTERNAL_URL && !StringUtils.hasText(url)) {
            throw new InvalidLessonMaterialException("Url is required for EXTERNAL_URL materials");
        }

        if (provider == LessonMaterialProvider.CLOUDFLARE_STREAM && !StringUtils.hasText(providerAssetId)) {
            throw new InvalidLessonMaterialException("Podaj ID wideo z Cloudflare Stream.");
        }
    }
}
