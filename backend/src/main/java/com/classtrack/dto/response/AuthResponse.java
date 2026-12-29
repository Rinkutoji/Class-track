package com.classtrack.dto.response;

public record AuthResponse(String accessToken, long expiresInSeconds, CurrentUserResponse user) {

    @Override
    public String toString() {
        return "AuthResponse[user=" + user + "]";
    }
}
