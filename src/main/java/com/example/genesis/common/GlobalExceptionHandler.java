package com.example.genesis.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * Returns compact, non-leaky error bodies. Validation errors get a 400 with a
 * short reason; ResponseStatusException (404, 401, etc.) is allowed to propagate
 * so Spring handles it correctly; anything else unexpected becomes a generic 500
 * with no stack trace or internal detail (fixes CWE-209 information exposure).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> onValidation(MethodArgumentNotValidException ex) {
        String reason = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .orElse("Invalid request");
        return ResponseEntity.badRequest().body(Map.of("error", reason));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> onOther(Exception ex) {
        // ResponseStatusException (404, 401, etc.) should be handled by Spring, not here
        if (ex instanceof ResponseStatusException) {
            throw (ResponseStatusException) ex;
        }
        // Log the full exception for debugging, but return generic message to client
        log.error("Uncaught exception in controller", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Internal server error"));
    }
}

