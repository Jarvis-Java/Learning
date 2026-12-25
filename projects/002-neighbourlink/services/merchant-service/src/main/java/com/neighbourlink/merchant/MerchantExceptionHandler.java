package com.neighbourlink.merchant;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;

@RestControllerAdvice
public class MerchantExceptionHandler {
    @ExceptionHandler(EmptyResultDataAccessException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError missing(EmptyResultDataAccessException ex) { return new ApiError("MERCHANT_NOT_FOUND", "Merchant or store not found", Instant.now()); }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ApiError forbidden(AccessDeniedException ex) { return new ApiError("FORBIDDEN", ex.getMessage(), Instant.now()); }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError invalid(IllegalArgumentException ex) { return new ApiError("INVALID_REQUEST", ex.getMessage(), Instant.now()); }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError conflict(IllegalStateException ex) { return new ApiError("MERCHANT_STATE_CONFLICT", ex.getMessage(), Instant.now()); }
    public record ApiError(String code, String message, Instant timestamp) {}
}
