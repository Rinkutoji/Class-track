package com.classtrack.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

@ConfigurationProperties("app.security")
public record SecurityProperties(
        String jwtSecret,
        Duration accessTokenTtl,
        Duration refreshTokenTtl,
        boolean cookieSecure,
        List<String> corsAllowedOrigins,
        int maxFailedLogins,
        int maxFailedLoginsPerAddress,
        Duration lockDuration) {

    public SecurityProperties {
        if (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "Set the JWT_SECRET environment variable to at least 32 bytes");
        }
        corsAllowedOrigins = corsAllowedOrigins == null
                ? List.of()
                : corsAllowedOrigins.stream().filter(origin -> !origin.isBlank()).toList();
    }

    /** Keeps the signing secret out of logs. */
    @Override
    public String toString() {
        return "SecurityProperties[accessTokenTtl=" + accessTokenTtl + ", cookieSecure=" + cookieSecure + "]";
    }
}
