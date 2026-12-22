package com.gy.logsnap.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EmployeeDTO(
        Long id,
        String employeeCode,
        String firstName,
        String lastName,
        String email,
        String role,
        String phone,
        String designation,
        Long departmentId,
        String department,
        Long managerId,
        String managerName,
        LocalDate dateOfJoining,
        LocalDate dateOfBirth,
        String gender,
        String location,
        BigDecimal annualCtc,
        boolean active) {
}
