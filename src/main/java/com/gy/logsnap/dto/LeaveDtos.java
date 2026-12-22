package com.gy.logsnap.dto;

import com.gy.logsnap.entity.LeaveStatus;
import com.gy.logsnap.entity.LeaveType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;

public final class LeaveDtos {

    private LeaveDtos() {
    }

    public record Apply(
            @NotNull LeaveType leaveType,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @NotBlank @Size(max = 500) String reason) {
    }

    public record Review(@Size(max = 500) String comment) {
    }

    public record Response(Long id, Long employeeId, String employeeName, String employeeCode, LeaveType leaveType,
                           LocalDate startDate, LocalDate endDate, int days, String reason, LeaveStatus status,
                           String reviewedBy, String reviewComment, Instant createdAt, Instant reviewedAt) {
    }

    /** quota and available are null for unlimited leave types. */
    public record Balance(LeaveType leaveType, Integer quota, int used, int pending, Integer available) {
    }
}
