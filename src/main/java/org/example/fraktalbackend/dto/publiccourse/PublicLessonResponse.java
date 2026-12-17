package org.example.fraktalbackend.dto.publiccourse;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.UUID;

@Data
@AllArgsConstructor
public class PublicLessonResponse {
    private UUID id;
    private String title;
    private String description;
    private Integer position;
    private boolean free;
    private Integer durationMinutes;
}
