package de.sportplatzfinder.backend.exception;

import java.time.Instant;
import java.util.Map;

import org.springframework.http.HttpStatus;

public record ApiErrorResponse(
        int status,
        String error,
        String message,
        Instant timestamp,
        Map<String, String> fieldErrors) {

    public ApiErrorResponse(HttpStatus status, String message) {
        this(status.value(), status.getReasonPhrase(), message, Instant.now(), Map.of());
    }

    public ApiErrorResponse(HttpStatus status, String message, Map<String, String> fieldErrors) {
        this(status.value(), status.getReasonPhrase(), message, Instant.now(), fieldErrors);
    }

}
