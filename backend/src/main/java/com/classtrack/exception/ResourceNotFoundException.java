package com.classtrack.exception;

import org.springframework.http.HttpStatus;

/** Also used for records the current user may not see. */
public class ResourceNotFoundException extends ApiException {

    public ResourceNotFoundException(String resource, Object id) {
        super(HttpStatus.NOT_FOUND, "NOT_FOUND", resource + " not found: " + id);
    }
}
