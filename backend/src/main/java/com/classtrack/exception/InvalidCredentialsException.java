package com.classtrack.exception;

import org.springframework.http.HttpStatus;

/** One message for every cause, so it does not reveal which usernames exist. */
public class InvalidCredentialsException extends ApiException {

    public InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid username or password");
    }
}
