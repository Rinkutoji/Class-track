package com.classtrack.exception;

import com.classtrack.dto.common.ErrorResponse;
import com.classtrack.dto.common.ErrorResponse.FieldIssue;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;

/** Turns every error into the same JSON shape and never leaks stack traces. */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApi(ApiException ex) {
        return error(ex.getStatus(), ex.getCode(), ex.getMessage(), List.of());
    }

    /** Thrown by @PreAuthorize and by AccessPolicy. Without this they would become a 500. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleDenied(AccessDeniedException ex) {
        return error(HttpStatus.FORBIDDEN, "FORBIDDEN", "You are not allowed to do this", List.of());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraint(ConstraintViolationException ex) {
        List<FieldIssue> issues = ex.getConstraintViolations().stream()
                .map(v -> new FieldIssue(v.getPropertyPath().toString(), v.getMessage()))
                .toList();
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Validation failed", issues);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleIntegrity(DataIntegrityViolationException ex) {
        // The database message names tables and columns, so log it and keep the reply generic.
        log.warn("Data integrity violation", ex);
        return error(HttpStatus.CONFLICT, "CONFLICT", "The data conflicts with an existing record", List.of());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleStale(OptimisticLockingFailureException ex) {
        return error(HttpStatus.CONFLICT, "STALE_DATA",
                "Someone else changed this record. Reload and try again", List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        log.error("Unhandled error", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong", List.of());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldIssue> issues = new java.util.ArrayList<>(ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new FieldIssue(e.getField(), e.getDefaultMessage()))
                .toList());
        ex.getBindingResult().getGlobalErrors()
                .forEach(e -> issues.add(new FieldIssue(e.getObjectName(), e.getDefaultMessage())));
        Object body = ErrorResponse.of("VALIDATION_ERROR", "Validation failed", issues);
        return new ResponseEntity<>(body, headers, status);
    }

    /** Covers the standard Spring MVC errors such as bad JSON, 404 and 405. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        HttpStatus resolved = HttpStatus.resolve(status.value());
        String code = resolved != null ? resolved.name() : "ERROR";
        String message = resolved != null ? resolved.getReasonPhrase() : "Request failed";
        Object envelope = ErrorResponse.of(code, message, List.of());
        return new ResponseEntity<>(envelope, headers, status);
    }

    private ResponseEntity<ErrorResponse> error(
            HttpStatus status, String code, String message, List<FieldIssue> issues) {
        return ResponseEntity.status(status).body(ErrorResponse.of(code, message, issues));
    }
}
