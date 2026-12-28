package com.classtrack.dto.common;

import java.util.List;

public record ErrorResponse(boolean success, Error error) {

    public record Error(String code, String message, List<FieldIssue> details) {
    }

    public record FieldIssue(String field, String message) {
    }

    public static ErrorResponse of(String code, String message, List<FieldIssue> details) {
        return new ErrorResponse(false, new Error(code, message, details));
    }
}
