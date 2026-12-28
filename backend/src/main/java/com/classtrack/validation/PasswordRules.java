package com.classtrack.validation;

import java.nio.charset.StandardCharsets;

public final class PasswordRules {

    private static final int MIN_CHARS = 8;
    /** BCrypt only reads the first 72 bytes. Khmer characters take 3 bytes each. */
    private static final int MAX_BYTES = 72;

    private PasswordRules() {
    }

    public static boolean isStrong(String password) {
        return password != null
                && password.length() >= MIN_CHARS
                && password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES
                && password.chars().anyMatch(Character::isLetter)
                && password.chars().anyMatch(Character::isDigit);
    }
}
