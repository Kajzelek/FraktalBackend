package org.example.fraktalbackend.video;

import org.example.fraktalbackend.model.LessonMaterialStatus;

/** To, co Cloudflare wie o filmie: czy jest gotowy do odtwarzania i ile trwa. */
public record CloudflareVideoInfo(LessonMaterialStatus status, Integer durationSeconds) {
}
