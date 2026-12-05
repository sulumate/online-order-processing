package kz.aitu.orders.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties("orderflow.security")
public record SecurityProperties(
        String issuer,
        String jwtSecret,
        Duration accessTokenTtl,
        List<String> allowedOrigins
) {
    public SecurityProperties {
        allowedOrigins = List.copyOf(allowedOrigins);
        if (jwtSecret == null || jwtSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT secret must contain at least 32 UTF-8 bytes");
        }
    }
}

