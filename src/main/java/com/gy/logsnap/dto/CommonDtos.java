package com.gy.logsnap.dto;

import com.gy.logsnap.entity.Department;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Small shared DTOs. */
public final class CommonDtos {

    private CommonDtos() {
    }

    public record LabelValue(String label, double value) {
    }

    public record Message(String message) {
    }

    public record DirectoryEntry(Long id, String name, String employeeCode, String designation, String department) {
    }

    public record DepartmentDto(Long id, String name, String description, long headcount) {
    }

    public record DepartmentRequest(@NotBlank @Size(max = 100) String name, @Size(max = 255) String description) {
    }

    public record HolidayDto(Long id, String name, LocalDate date, boolean optional, String dayOfWeek) {
    }

    public record HolidayRequest(@NotBlank @Size(max = 120) String name, @NotNull LocalDate date, boolean optional) {
    }

    public static DepartmentDto toDto(Department d, long headcount) {
        return new DepartmentDto(d.getId(), d.getName(), d.getDescription(), headcount);
    }
}
