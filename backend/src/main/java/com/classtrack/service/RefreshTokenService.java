package com.classtrack.service;

import com.classtrack.entity.RefreshToken;
import com.classtrack.entity.User;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.exception.SessionExpiredException;
import com.classtrack.repository.RefreshTokenRepository;
import com.classtrack.security.SecurityProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Refresh tokens are random strings. Only their SHA-256 hash is stored, so a copy of
 * the database cannot be used to sign in. Each token is swapped for a new one when used.
 */
@Service
public class RefreshTokenService {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);

    public record Rotation(User user, String newToken) {
    }

    private record Created(RefreshToken token, String raw) {
    }

    private static final Duration REPLAY_GRACE = Duration.ofSeconds(10);

    private final RefreshTokenRepository tokens;
    private final SecurityProperties properties;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository tokens, SecurityProperties properties, Clock clock) {
        this.tokens = tokens;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public String issue(User user) {
        return create(user).raw();
    }

    /**
     * Swaps a token for a new one.
     *
     * <p>A swapped token can come back for an innocent reason: the page was reloaded or
     * the connection dropped before the new cookie arrived. That is accepted for a few
     * seconds. After that, two parties hold the token, so every session of the user ends.
     * noRollbackFor keeps that revocation.
     */
    @Transactional(noRollbackFor = SessionExpiredException.class)
    public Rotation rotate(String raw) {
        RefreshToken token = tokens.findForUpdate(hash(raw)).orElseThrow(SessionExpiredException::new);
        User user = token.getUser();
        if (!token.getExpiresAt().isAfter(now()) || user.getStatus() != ActiveStatus.ACTIVE) {
            throw new SessionExpiredException();
        }

        if (token.getRevokedAt() == null) {
            Created next = create(user);
            token.setRevokedAt(now());
            token.setReplacedBy(next.token());
            return new Rotation(user, next.raw());
        }

        RefreshToken successor = token.getReplacedBy();
        if (successor == null) {
            // Ended by logout or a password change. Nothing suspicious.
            throw new SessionExpiredException();
        }
        if (successor.getRevokedAt() == null && token.getRevokedAt().plus(REPLAY_GRACE).isAfter(now())) {
            // Replace the token that probably never reached the browser.
            Created next = create(user);
            successor.setRevokedAt(now());
            successor.setReplacedBy(next.token());
            token.setReplacedBy(next.token());
            return new Rotation(user, next.raw());
        }
        log.warn("Used refresh token presented again for user id {}", user.getId());
        revokeAll(user.getId());
        throw new SessionExpiredException();
    }

    private Created create(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(hash(raw));
        token.setExpiresAt(now().plus(properties.refreshTokenTtl()));
        return new Created(tokens.save(token), raw);
    }

    @Transactional
    public void revoke(String raw) {
        tokens.findForUpdate(hash(raw))
                .filter(token -> token.getRevokedAt() == null)
                .ifPresent(token -> token.setRevokedAt(now()));
    }

    @Transactional
    public void revokeAll(Long userId) {
        Instant now = now();
        tokens.findByUserIdAndRevokedAtIsNull(userId).forEach(token -> token.setRevokedAt(now));
    }

    private Instant now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }

    private static String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
