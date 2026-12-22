package com.gy.logsnap.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Typed application settings bound from the {@code app.*} properties.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(String timezone, Jwt jwt, Cors cors, Admin admin, Seed seed) {

    public record Jwt(String secret, long accessTokenMinutes, long refreshTokenDays) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    public record Admin(String signupCode, String bootstrapEmail, String bootstrapPassword) {
    }

    public record Seed(boolean enabled) {
    }
}
