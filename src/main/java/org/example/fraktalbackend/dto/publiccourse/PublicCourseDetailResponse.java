package org.example.fraktalbackend.dto.publiccourse;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class PublicCourseDetailResponse {
    private PublicCourseSummaryResponse course;
    private List<PublicChapterResponse> chapters;
}
