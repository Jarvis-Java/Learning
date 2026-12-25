package com.neighbourlink.catalog;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;

@RestControllerAdvice
public class CatalogExceptionHandler {
    @ExceptionHandler(EmptyResultDataAccessException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError missing(EmptyResultDataAccessException ex) { return new ApiError("PRODUCT_NOT_FOUND", "Product not found", Instant.now()); }
    @ExceptionHandler(jakarta.persistence.EntityNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError missingEntity(jakarta.persistence.EntityNotFoundException ex) { return new ApiError("PRODUCT_NOT_FOUND", ex.getMessage(), Instant.now()); }
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ApiError forbidden(AccessDeniedException ex) { return new ApiError("FORBIDDEN", ex.getMessage(), Instant.now()); }
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError duplicate(DataIntegrityViolationException ex) { return new ApiError("CATALOG_CONFLICT", "SKU already exists for this store", Instant.now()); }
    public record ApiError(String code, String message, Instant timestamp) {}
}
