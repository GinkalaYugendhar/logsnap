package com.gy.logsnap.dto;

import com.gy.logsnap.entity.RequestStatus;
import com.gy.logsnap.entity.RequestType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class RequestDtos {

    private RequestDtos() {
    }

    public record Create(
            @NotNull RequestType type,
            @Size(max = 80) String category,
            @NotBlank @Size(max = 200) String subject,
            @Size(max = 2000) String description,
            @Positive BigDecimal amount) {
    }

    public record Update(@NotNull RequestStatus status, @Size(max = 1000) String response) {
    }

    public record Response(Long id, Long employeeId, String employeeName, RequestType type, String category,
                           String subject, String description, BigDecimal amount, RequestStatus status,
                           String response, Instant createdAt, Instant updatedAt) {
    }
}
