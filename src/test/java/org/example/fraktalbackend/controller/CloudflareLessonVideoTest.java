package org.example.fraktalbackend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.example.fraktalbackend.model.Chapter;
import org.example.fraktalbackend.model.Course;
import org.example.fraktalbackend.model.Enrollment;
import org.example.fraktalbackend.model.Lesson;
import org.example.fraktalbackend.model.Role;
import org.example.fraktalbackend.model.User;
import org.example.fraktalbackend.repository.ChapterRepository;
import org.example.fraktalbackend.repository.LessonRepository;
import org.example.fraktalbackend.video.TestSigningKeys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Wideo z Cloudflare Stream: admin podpina film po ID, a podpisany link dostaje tylko ktoś,
 * kto ma dostęp do lekcji (kupiony kurs albo darmowa lekcja).
 */
@SpringBootTest
class CloudflareLessonVideoTest extends PaymentIntegrationTestBase {
    private static final String VIDEO_ID = "ea95132c15732412d22c1476fa83f27a";
    private static final String PLAYER_PREFIX = "https://customer-abc123.cloudflarestream.com/";

    @DynamicPropertySource
    static void cloudflare(DynamicPropertyRegistry registry) {
        registry.add("app.video.cloudflare.customer-code", () -> "abc123");
        registry.add("app.video.cloudflare.signing-key-id", () -> "key-id-1");
        registry.add("app.video.cloudflare.signing-key", TestSigningKeys::jwkBase64);
    }

    @Autowired
    private ChapterRepository chapterRepository;

    @Autowired
    private LessonRepository lessonRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private Course course;
    private Lesson paidLesson;
    private Lesson freeLesson;

    @BeforeEach
    void setUp() throws Exception {
        User admin = createUser(Role.ROLE_ADMIN);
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

        attachCloudflareVideo(admin, freeLesson, VIDEO_ID);
        attachCloudflareVideo(admin, paidLesson, "https://customer-abc123.cloudflarestream.com/" + VIDEO_ID + "/iframe");
    }

    @Test
    void adminPastesLinkAndOnlyTheVideoIdIsStored() throws Exception {
        User admin = createUser(Role.ROLE_ADMIN);

        mockMvc.perform(get("/api/chapters/{chapterId}/lessons", paidLesson.getChapter().getId())
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].videoProvider").value("CLOUDFLARE_STREAM"))
                .andExpect(jsonPath("$[1].videoAssetId").value(VIDEO_ID))
                .andExpect(jsonPath("$[1].videoStatus").value("READY"))
                .andExpect(jsonPath("$[1].videoUrl").doesNotExist());
    }

    @Test
    void studentWithoutPurchaseGetsNoPlayerLinkForPaidLesson() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);

        String body = mockMvc.perform(get("/api/lessons/{lessonId}/play", paidLesson.getId())
                        .header("Authorization", bearer(student)))
                .andExpect(status().isForbidden())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain(PLAYER_PREFIX);
    }

    @Test
    void studentWhoBoughtCourseGetsSignedShortLivedLink() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);
        enrollmentRepository.save(Enrollment.builder().user(student).course(course).build());

        String url = playerUrl(student, paidLesson);

        Claims claims = verify(url);
        assertThat(claims.getSubject()).isEqualTo(VIDEO_ID);
        assertThat(claims.getExpiration()).isAfter(new java.util.Date());
        assertThat(claims.getExpiration().getTime() - System.currentTimeMillis())
                .isLessThanOrEqualTo(121L * 60 * 1000);
    }

    @Test
    void freePreviewLessonWorksForEveryLoggedInUser() throws Exception {
        User student = createUser(Role.ROLE_STUDENT);

        assertThat(verify(playerUrl(student, freeLesson)).getSubject()).isEqualTo(VIDEO_ID);
    }

    @Test
    void switchingBackToExternalLinkRemovesCloudflareVideo() throws Exception {
        User admin = createUser(Role.ROLE_ADMIN);

        mockMvc.perform(put("/api/admin/lessons/{lessonId}", paidLesson.getId())
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Płatna","position":1,"free":false,
                                 "videoProvider":"EXTERNAL_URL","videoUrl":"https://example.com/film.mp4"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.videoProvider").value("EXTERNAL_URL"))
                .andExpect(jsonPath("$.videoAssetId").doesNotExist())
                .andExpect(jsonPath("$.videoUrl").value("https://example.com/film.mp4"));
    }

    private void attachCloudflareVideo(User admin, Lesson lesson, String pasted) throws Exception {
        mockMvc.perform(put("/api/admin/lessons/{lessonId}", lesson.getId())
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "title", lesson.getTitle(),
                                "position", lesson.getPosition(),
                                "free", lesson.isFree(),
                                "videoProvider", "CLOUDFLARE_STREAM",
                                "videoAssetId", pasted))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.videoAssetId").value(VIDEO_ID));
    }

    private String playerUrl(User user, Lesson lesson) throws Exception {
        String body = mockMvc.perform(get("/api/lessons/{lessonId}/play", lesson.getId())
                        .header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.primaryVideo.provider").value("CLOUDFLARE_STREAM"))
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        String url = json.path("primaryVideo").path("url").asText();
        assertThat(url).startsWith(PLAYER_PREFIX).endsWith("/iframe");
        return url;
    }

    private static Claims verify(String url) {
        String token = url.substring(PLAYER_PREFIX.length(), url.length() - "/iframe".length());
        return Jwts.parserBuilder()
                .setSigningKey(TestSigningKeys.KEY_PAIR.getPublic())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}
