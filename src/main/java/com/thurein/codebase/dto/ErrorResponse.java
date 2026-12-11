package com.thurein.codebase.dto;

import java.time.LocalDateTime;
import java.util.Map;

/** One shared error shape for every expected API error (design section 5.3). */
public record ErrorResponse(
        int status,
        String message,
        LocalDateTime timestamp,
        Map<String, String> fieldErrors
) {
    public ErrorResponse(int status, String message) {
        this(status, message, LocalDateTime.now(), null);
    }

    public ErrorResponse(int status, String message, Map<String, String> fieldErrors) {
        this(status, message, LocalDateTime.now(), fieldErrors);
    }
}
