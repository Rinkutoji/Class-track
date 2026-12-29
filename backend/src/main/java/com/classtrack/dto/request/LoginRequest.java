package com.classtrack.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Students sign in with their student code, which is their username.
 * The pattern matters: the database collation ignores some invisible characters,
 * which could otherwise be used to dodge the attempt limit.
 */
public record LoginRequest(
        @NotBlank @Size(max = 50) @Pattern(regexp = "[A-Za-z0-9._-]+") String username,
        @NotBlank @Size(max = 100) String password) {

    @Override
    public String toString() {
        return "LoginRequest[username=" + username + "]";
    }
}
