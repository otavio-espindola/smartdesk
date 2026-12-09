package com.smartdesk.common.api;

import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Map;

public record ApiError(
        Instant timestamp,
        int status,
        String code,
        String message,
        Map<String, String> details
) {
    public static ApiError of(HttpStatus status, String message) {
        return new ApiError(Instant.now(), status.value(), status.name(), message, Map.of());
    }

    public static ApiError of(HttpStatus status, String message, Map<String, String> details) {
        return new ApiError(Instant.now(), status.value(), status.name(), message, details);
    }
}
