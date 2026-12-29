package com.classtrack.exception;

import org.springframework.http.HttpStatus;

/** The refresh token is missing, unknown, expired or already used. */
public class SessionExpiredException extends ApiException {

    public SessionExpiredException() {
        super(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "Your session has ended. Sign in again");
    }
}
