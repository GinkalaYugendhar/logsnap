package com.gy.logsnap.dto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        EmployeeDTO user) {
}
