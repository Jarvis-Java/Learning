package com.neighbourlink.orders;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;

@RestControllerAdvice
public class OrderApiExceptionHandler {
    @ExceptionHandler(IllegalOrderTransitionException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError transition(IllegalOrderTransitionException ex) { return new ApiError("INVALID_ORDER_TRANSITION", ex.getMessage(), Instant.now()); }
    @ExceptionHandler(EntityNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError missing(EntityNotFoundException ex) { return new ApiError("ORDER_NOT_FOUND", ex.getMessage(), Instant.now()); }
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError badRequest(IllegalArgumentException ex) { return new ApiError("INVALID_REQUEST", ex.getMessage(), Instant.now()); }
    public record ApiError(String code, String message, Instant timestamp) {}

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ApiError forbidden(AccessDeniedException ex) { return new ApiError("FORBIDDEN", ex.getMessage(), java.time.Instant.now()); }
}
