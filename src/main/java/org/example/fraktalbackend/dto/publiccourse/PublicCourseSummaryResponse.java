package org.example.fraktalbackend.dto.publiccourse;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Kurs widoczny na publicznej stronie sprzedażowej (bez logowania).
 * Nie zawiera linków do wideo ani PDF.
 */
@Data
@AllArgsConstructor
public class PublicCourseSummaryResponse {
    private UUID id;
    private String title;
    private String description;
    private String category;
    private String thumbnailUrl;
    private BigDecimal price;
    private int chaptersCount;
    private int lessonsCount;
    private int totalDurationMinutes;
    private int freeLessonsCount;
    private UUID firstFreeLessonId;
}
