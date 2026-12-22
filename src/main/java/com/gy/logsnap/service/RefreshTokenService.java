package com.gy.logsnap.service;

import com.gy.logsnap.config.AppProperties;
import com.gy.logsnap.entity.RefreshToken;
import com.gy.logsnap.entity.User;
import com.gy.logsnap.exception.UnauthorizedException;
import com.gy.logsnap.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final AppProperties props;

    @Transactional
    public RefreshToken create(User user) {
        byte[] bytes = new byte[48];
        RANDOM.nextBytes(bytes);
        RefreshToken token = RefreshToken.builder()
                .token(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes))
                .user(user)
                .expiryDate(Instant.now().plus(Duration.ofDays(props.jwt().refreshTokenDays())))
                .revoked(false)
                .build();
        return repository.save(token);
    }

    /** Returns the stored token when it is known, not revoked and not expired. */
    @Transactional(readOnly = true)
    public RefreshToken verify(String value) {
        RefreshToken token = lookup(value)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));
        if (token.isRevoked() || token.isExpired()) {
            throw new UnauthorizedException("Refresh token expired. Please sign in again.");
        }
        return token;
    }

    @Transactional
    public void revoke(String value) {
        lookup(value).ifPresent(t -> t.setRevoked(true));
    }

    /**
     * MySQL compares strings case-insensitively by default, so the database match is re-checked exactly here:
     * refresh tokens are case-sensitive secrets.
     */
    private java.util.Optional<RefreshToken> lookup(String value) {
        if (value == null) {
            return java.util.Optional.empty();
        }
        return repository.findByToken(value).filter(t -> t.getToken().equals(value));
    }

    @Transactional
    public void revokeAllForUser(Long userId) {
        repository.revokeAllForUser(userId);
    }

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void purgeStaleTokens() {
        int removed = repository.deleteExpiredOrRevoked(Instant.now());
        if (removed > 0) {
            log.info("Purged {} stale refresh tokens", removed);
        }
    }
}
