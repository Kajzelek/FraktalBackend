package org.example.fraktalbackend.controller;

import lombok.RequiredArgsConstructor;
import org.example.fraktalbackend.dto.publiccourse.PublicCourseDetailResponse;
import org.example.fraktalbackend.dto.publiccourse.PublicCourseSummaryResponse;
import org.example.fraktalbackend.service.PublicCourseService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicCourseController {
    private final PublicCourseService publicCourseService;

    @GetMapping("/courses")
    public ResponseEntity<List<PublicCourseSummaryResponse>> getCourses() {
        return ResponseEntity.ok(publicCourseService.getPublishedCourses());
    }

    @GetMapping("/courses/{courseId}")
    public ResponseEntity<PublicCourseDetailResponse> getCourse(@PathVariable UUID courseId) {
        return ResponseEntity.ok(publicCourseService.getPublishedCourse(courseId));
    }
}
