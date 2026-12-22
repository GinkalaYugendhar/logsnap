package com.gy.logsnap.controller;

import com.gy.logsnap.dto.AuthResponse;
import com.gy.logsnap.dto.CommonDtos.Message;
import com.gy.logsnap.dto.RefreshRequest;
import com.gy.logsnap.service.AuthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication")
public class RefreshTokenController {

    private final AuthService authService;

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    public Message logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());
        return new Message("Signed out");
    }
}
