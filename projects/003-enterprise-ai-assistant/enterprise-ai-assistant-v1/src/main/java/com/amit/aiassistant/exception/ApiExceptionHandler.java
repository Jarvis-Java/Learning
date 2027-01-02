package com.amit.aiassistant.exception;

import com.amit.aiassistant.service.RateLimitService;
import com.amit.aiassistant.service.UsageBudgetService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException ex) {
        return problem(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Request validation failed");
    }

    @ExceptionHandler(RateLimitService.RateLimitExceededException.class)
    ProblemDetail rateLimit(RateLimitService.RateLimitExceededException ex) {
        return problem(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
    }

    @ExceptionHandler(UsageBudgetService.TokenBudgetExceededException.class)
    ProblemDetail budget(UsageBudgetService.TokenBudgetExceededException ex) {
        return problem(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail responseStatus(ResponseStatusException ex) {
        HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
        return problem(status, ex.getReason());
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception ex) {
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected server error occurred");
    }

    private ProblemDetail problem(HttpStatus status, String detail) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(
                status, detail == null ? "Request failed" : detail);
        p.setType(URI.create("https://api.example.com/problems/" + status.value()));
        p.setTitle(status.getReasonPhrase());
        return p;
    }
}
