package com.neighbourlink.fulfillment;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;

@RestControllerAdvice
public class FulfillmentExceptionHandler {
    @ExceptionHandler(EntityNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError missing(EntityNotFoundException ex) { return new ApiError("DELIVERY_JOB_NOT_FOUND", ex.getMessage(), Instant.now()); }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError badRequest(IllegalArgumentException ex) { return new ApiError("INVALID_REQUEST", ex.getMessage(), Instant.now()); }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError conflict(IllegalStateException ex) { return new ApiError("INVALID_DELIVERY_TRANSITION", ex.getMessage(), Instant.now()); }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ApiError forbidden(AccessDeniedException ex) { return new ApiError("FORBIDDEN", ex.getMessage(), Instant.now()); }

    public record ApiError(String code, String message, Instant timestamp) {}
}
