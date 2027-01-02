package com.neighbourlink.notifications;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;

@RestControllerAdvice
public class NotificationExceptionHandler {
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError badRequest(IllegalArgumentException ex) { return new ApiError("INVALID_NOTIFICATION", ex.getMessage(), Instant.now()); }
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ApiError forbidden(AccessDeniedException ex) { return new ApiError("FORBIDDEN", ex.getMessage(), Instant.now()); }
    public record ApiError(String code, String message, Instant timestamp) {}
}
