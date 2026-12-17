package org.example.fraktalbackend.dto.lesson;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.example.fraktalbackend.model.LessonMaterialProvider;
import org.example.fraktalbackend.model.LessonMaterialStatus;

import java.util.UUID;

@Data
@AllArgsConstructor
public class LessonResponse {
    private UUID id;
    private String title;
    private String description;
    private Integer position;
    private String videoUrl;
    private String pdfUrl;
    private boolean free;
    private Integer durationMinutes;
    private UUID chapterId;
    /** Źródło głównego wideo lekcji: EXTERNAL_URL albo CLOUDFLARE_STREAM. */
    private LessonMaterialProvider videoProvider;
    /** ID wideo w Cloudflare Stream (samo ID nie pozwala obejrzeć filmu, potrzebny jest podpisany link). */
    private String videoAssetId;
    private LessonMaterialStatus videoStatus;
}
