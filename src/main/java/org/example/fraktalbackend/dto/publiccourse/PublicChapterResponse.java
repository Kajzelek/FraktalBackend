package org.example.fraktalbackend.dto.publiccourse;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
public class PublicChapterResponse {
    private UUID id;
    private String title;
    private Integer position;
    private List<PublicLessonResponse> lessons;
}
