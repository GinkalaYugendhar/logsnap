package com.gy.logsnap.dto;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Fields an employee may change on their own profile. */
public record ProfileUpdateRequest(
        @Size(max = 20) String phone,
        @Size(max = 100) String location,
        @Size(max = 20) String gender,
        @Past LocalDate dateOfBirth) {
}
