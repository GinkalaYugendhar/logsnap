package com.gy.logsnap.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Admin payload used to create or update an employee. Password is required on create only. */
public record EmployeeRequest(
        @NotBlank @Size(max = 60) String firstName,
        @NotBlank @Size(max = 60) String lastName,
        @NotBlank @Email @Size(max = 190) String email,
        @Size(min = 8, max = 72) String password,
        @Size(max = 20) String phone,
        @Size(max = 100) String designation,
        Long departmentId,
        Long managerId,
        @NotNull LocalDate dateOfJoining,
        @Past LocalDate dateOfBirth,
        @Size(max = 20) String gender,
        @Size(max = 100) String location,
        @NotNull @PositiveOrZero BigDecimal annualCtc,
        String role,
        Boolean active) {
}
