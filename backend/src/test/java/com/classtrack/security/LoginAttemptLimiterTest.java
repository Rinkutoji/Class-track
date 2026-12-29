package com.classtrack.security;

import com.classtrack.exception.TooManyRequestsException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginAttemptLimiterTest {

    private static class MovingClock extends Clock {
        private Instant now = Instant.parse("2026-12-01T00:00:00Z");

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    private final MovingClock clock = new MovingClock();
    private final LoginAttemptLimiter limiter = new LoginAttemptLimiter(new SecurityProperties(
            "a-signing-key-that-is-long-enough-000", Duration.ofMinutes(15), Duration.ofDays(7),
            true, List.of(), 3, 5, Duration.ofMinutes(15)), clock);

    @Test
    void locksAfterTheLimitAndOpensAgainLater() {
        for (int i = 0; i < 3; i++) {
            limiter.attempt("sok", "1.1.1.1");
        }
        assertThatThrownBy(() -> limiter.attempt("SOK", "1.1.1.1"))
                .isInstanceOf(TooManyRequestsException.class);

        clock.now = clock.now.plus(Duration.ofMinutes(16));
        assertThatCode(() -> limiter.attempt("sok", "1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void successfulSignInsDoNotAddUp() {
        for (int i = 0; i < 20; i++) {
            limiter.attempt("dara", "1.1.1.1");
            limiter.succeeded("dara", "1.1.1.1");
        }
        assertThatCode(() -> limiter.attempt("dara", "1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void oneAddressCannotTryManyUsernames() {
        for (int i = 0; i < 5; i++) {
            limiter.attempt("user" + i, "2.2.2.2");
        }
        assertThatThrownBy(() -> limiter.attempt("user-next", "2.2.2.2"))
                .isInstanceOf(TooManyRequestsException.class);
    }
}
