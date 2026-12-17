package org.example.fraktalbackend.dto.lesson;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import org.example.fraktalbackend.model.LessonMaterialProvider;

@Data
public class UpdateLessonRequest {
    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    @NotNull(message = "Position is required")
    @PositiveOrZero(message = "Position cannot be negative")
    private Integer position;

    private String videoUrl;

    /**
     * Skąd jest wideo lekcji: EXTERNAL_URL (pole videoUrl) albo CLOUDFLARE_STREAM (pole videoAssetId).
     * Brak wartości = wideo bez zmian.
     */
    private LessonMaterialProvider videoProvider;

    /** ID wideo z Cloudflare Stream (albo dowolny link z Cloudflare zawierający to ID). */
    private String videoAssetId;
    private String pdfUrl;

    @NotNull(message = "Free flag is required")
    private Boolean free;

    @PositiveOrZero(message = "Duration cannot be negative")
    private Integer durationMinutes;
}
