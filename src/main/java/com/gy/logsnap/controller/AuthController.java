package com.gy.logsnap.controller;

import com.gy.logsnap.dto.AuthRequest;
import com.gy.logsnap.dto.AuthResponse;
import com.gy.logsnap.dto.EmployeeDTO;
import com.gy.logsnap.dto.SignupRequest;
import com.gy.logsnap.security.model.AppUserPrincipal;
import com.gy.logsnap.service.AuthService;
import com.gy.logsnap.service.EmployeeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication")
public class AuthController {

    private final AuthService authService;
    private final EmployeeService employeeService;

    @PostMapping("/signup")
    public ResponseEntity<AuthResponse> signup(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.signup(request));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody AuthRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public EmployeeDTO me(@AuthenticationPrincipal AppUserPrincipal me) {
        return employeeService.getProfile(me.getId());
    }
}
