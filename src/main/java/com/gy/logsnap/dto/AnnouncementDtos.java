package com.gy.logsnap.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class AnnouncementDtos {

    private AnnouncementDtos() {
    }

    public record AnnouncementDto(Long id, String title, String body, String authorName, boolean pinned,
                                  Instant createdAt) {
    }

    public record AnnouncementRequest(
            @NotBlank @Size(max = 150) String title,
            @NotBlank @Size(max = 2000) String body,
            boolean pinned) {
    }
}
