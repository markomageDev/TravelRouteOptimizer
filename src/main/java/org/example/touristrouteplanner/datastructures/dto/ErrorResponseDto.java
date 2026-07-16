package org.example.touristrouteplanner.datastructures.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * DTO for standardized errorCode responses across the API.
 * Provides a consistent structure for errorCode messages and validation failures.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponseDto(
        LocalDateTime       timestamp,
        int                 status,
        String              errorCode,
        String              message,
        Map<String, String> fieldErrors,
        String              path
) {
    /**
     * Constructor for simple errorCode responses without field-level validation errors
     */
    public ErrorResponseDto(LocalDateTime timestamp, int status, String error, String message, String path) {
        this(timestamp, status, error, message, null, path);
    }
}