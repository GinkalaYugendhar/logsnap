package com.gy.logsnap.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class EngageDtos {

    private EngageDtos() {
    }

    public record PostRequest(@NotBlank @Size(max = 1000) String content) {
    }

    public record PostDto(Long id, Long authorId, String authorName, String authorDesignation, String content,
                          int likes, boolean likedByMe, Instant createdAt) {
    }

    public record KudosRequest(
            @NotNull Long toEmployeeId,
            @NotBlank @Size(max = 40) String badge,
            @NotBlank @Size(max = 500) String message) {
    }

    public record KudosDto(Long id, Long fromId, String fromName, Long toId, String toName, String badge,
                           String message, Instant createdAt) {
    }

    public record KudosSummary(long received, long given) {
    }
}
