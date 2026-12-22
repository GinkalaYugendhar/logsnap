package com.gy.logsnap.service;

import com.gy.logsnap.config.AppProperties;
import com.gy.logsnap.dto.AuthRequest;
import com.gy.logsnap.dto.AuthResponse;
import com.gy.logsnap.dto.SignupRequest;
import com.gy.logsnap.entity.RefreshToken;
import com.gy.logsnap.entity.Role;
import com.gy.logsnap.entity.User;
import com.gy.logsnap.exception.BadRequestException;
import com.gy.logsnap.exception.ConflictException;
import com.gy.logsnap.repository.UserRepository;
import com.gy.logsnap.security.JwtService;
import com.gy.logsnap.security.model.AppUserPrincipal;
import com.gy.logsnap.security.service.LoginAttemptService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository users;
    private final EmployeeService employeeService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final LoginAttemptService loginAttempts;
    private final AppProperties props;

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        Role role = resolveRole(request);
        User user = users.save(User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(role)
                .build());
        employeeService.createForUser(user, request.firstName(), request.lastName(), request.phone());
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse login(AuthRequest request) {
        String email = request.email().trim().toLowerCase();
        loginAttempts.assertNotLocked(email);
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        } catch (BadCredentialsException ex) {
            loginAttempts.recordFailure(email);
            throw ex;
        }
        loginAttempts.recordSuccess(email);
        User user = users.findByEmailIgnoreCase(email).orElseThrow(() -> new BadCredentialsException("Invalid"));
        return issueTokens(user);
    }

    /** Rotates the refresh token: the presented one is revoked and a new pair is issued. */
    @Transactional
    public AuthResponse refresh(String refreshToken) {
        RefreshToken stored = refreshTokenService.verify(refreshToken);
        User user = stored.getUser();
        if (!user.isEnabled()) {
            throw new AccessDeniedException("This account has been deactivated");
        }
        refreshTokenService.revoke(refreshToken);
        return issueTokens(user);
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    private AuthResponse issueTokens(User user) {
        AppUserPrincipal principal = new AppUserPrincipal(user);
        String access = jwtService.generateAccessToken(principal);
        RefreshToken refresh = refreshTokenService.create(user);
        return new AuthResponse(access, refresh.getToken(), "Bearer", jwtService.accessTtlSeconds(),
                employeeService.getProfile(user.getId()));
    }

    private Role resolveRole(SignupRequest request) {
        if (request.role() == null || request.role().isBlank() || "EMPLOYEE".equalsIgnoreCase(request.role())) {
            return Role.EMPLOYEE;
        }
        if (!"ADMIN".equalsIgnoreCase(request.role())) {
            throw new BadRequestException("Unknown role: " + request.role());
        }
        String expected = props.admin() == null ? null : props.admin().signupCode();
        if (expected == null || expected.isBlank()) {
            throw new AccessDeniedException("Admin sign-up is disabled");
        }
        String given = request.adminCode() == null ? "" : request.adminCode();
        boolean ok = MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                given.getBytes(StandardCharsets.UTF_8));
        if (!ok) {
            throw new AccessDeniedException("Invalid admin access code");
        }
        return Role.ADMIN;
    }
}
