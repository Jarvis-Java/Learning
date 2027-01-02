package com.neighbourlink.inventory;

import org.springframework.http.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestControllerAdvice
public class InventoryExceptionHandler {
    @ExceptionHandler(InsufficientStockException.class)
    ResponseEntity<Map<String,String>> insufficient(InsufficientStockException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("code","INSUFFICIENT_STOCK","message",ex.getMessage()));
    }
    @ExceptionHandler(EntityNotFoundException.class)
    ResponseEntity<Map<String,String>> missing(EntityNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("code","INVENTORY_NOT_FOUND","message",ex.getMessage()));
    }
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String,String>> invalid(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("code","INVALID_REQUEST","message",ex.getMessage()));
    }
    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<Map<String,String>> conflict(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("code","INVENTORY_CONFLICT","message",ex.getMessage()));
    }
}
