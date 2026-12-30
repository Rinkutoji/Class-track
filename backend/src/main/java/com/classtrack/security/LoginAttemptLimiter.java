package com.classtrack.security;

import com.classtrack.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Slows down password guessing. Counts are kept in memory, which is enough for one
 * server: they reset on restart and are not shared between several instances.
 */
@Component
public class LoginAttemptLimiter {

    private static final int CLEANUP_SIZE = 10_000;

    private record Window(int attempts, Instant endsAt) {
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final SecurityProperties properties;
    private final Clock clock;

    public LoginAttemptLimiter(SecurityProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Counts an attempt before the password is checked, so that many parallel
     * guesses cannot all slip through. Call {@link #succeeded} when it was correct.
     */
    public void attempt(String username, String address) {
        Instant now = Instant.now(clock);
        if (windows.size() > CLEANUP_SIZE) {
            windows.values().removeIf(window -> !window.endsAt().isAfter(now));
        }
        // A blocked address must not be able to add an entry for every new username.
        Window fromAddress = windows.get("address:" + address);
        if (fromAddress != null && fromAddress.endsAt().isAfter(now)
                && fromAddress.attempts() >= properties.maxFailedLoginsPerAddress()) {
            throw tooMany();
        }
        count(userKey(username, address), properties.maxFailedLogins(), now);
        count("address:" + address, properties.maxFailedLoginsPerAddress(), now);
    }

    public void succeeded(String username, String address) {
        windows.remove(userKey(username, address));
        windows.computeIfPresent("address:" + address,
                (key, window) -> new Window(Math.max(0, window.attempts() - 1), window.endsAt()));
    }

    private void count(String key, int limit, Instant now) {
        Window window = windows.compute(key, (k, old) -> old == null || !old.endsAt().isAfter(now)
                ? new Window(1, now.plus(properties.lockDuration()))
                : new Window(Math.min(old.attempts() + 1, limit + 1), old.endsAt()));
        if (window.attempts() > limit) {
            throw tooMany();
        }
    }

    private static TooManyRequestsException tooMany() {
        return new TooManyRequestsException("Too many attempts. Try again later");
    }

    private static String userKey(String username, String address) {
        return "user:" + username.toLowerCase(Locale.ROOT) + "@" + address;
    }
}
