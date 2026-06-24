package com.hookflow.app.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * Centralized exception handler for the HookFlow application.
 * Provides consistent error responses and comprehensive logging.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // ==================== CUSTOM EXCEPTIONS ====================

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(ResourceNotFoundException ex) {
        log.warn("Resource not found: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "error", "Not Found",
                "message", ex.getMessage(),
                "timestamp", String.valueOf(System.currentTimeMillis())
        ));
    }

    @ExceptionHandler(InvalidMetaSignedRequestException.class)
    public ResponseEntity<Map<String, String>> handleInvalidSignedRequest(InvalidMetaSignedRequestException ex) {
        log.warn("Invalid Meta signed_request: {}", ex.getMessage());
        return ResponseEntity.badRequest().body(Map.of(
                "error", "Invalid signed_request",
                "message", ex.getMessage(),
                "timestamp", String.valueOf(System.currentTimeMillis())
        ));
    }

    @ExceptionHandler(InvalidWebhookSignatureException.class)
    public ResponseEntity<Map<String, String>> handleInvalidWebhookSignature(InvalidWebhookSignatureException ex) {
        log.warn("Invalid webhook signature: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                "error", "Invalid webhook signature",
                "message", ex.getMessage(),
                "timestamp", String.valueOf(System.currentTimeMillis())
        ));
    }

    // ==================== VALIDATION EXCEPTIONS ====================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        
        log.warn("Validation failed: {}", message);
        return ResponseEntity.badRequest().body(Map.of(
                "error", "Validation failed",
                "message", message,
                "timestamp", String.valueOf(System.currentTimeMillis())
        ));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
        log.warn("Invalid argument: {}", ex.getMessage());
        return ResponseEntity.badRequest().body(Map.of(
                "error", "Bad request",
                "message", ex.getMessage(),
                "timestamp", String.valueOf(System.currentTimeMillis())
        ));
    }

    // ==================== DATABASE EXCEPTIONS ====================

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        log.error("Database integrity constraint violated: {}", ex.getMessage(), ex);
        return ResponseEntity.badRequest().body(Map.of(
                "error", "Data integrity violation",
                "message", "The provided data violates database constraints",
                "timestamp", String.valueOf(System.currentTimeMillis())
        ));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, String>> handleDataAccessException(DataAccessException ex) {
        String errorMessage = ex.getMessage();
        
        if (errorMessage != null && errorMessage.contains("Communications link failure")) {
            log.error("Database connection failed - MySQL may be down: {}", ex.getMessage(), ex);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "error", "Database unavailable",
                    "message", "Unable to connect to database. Please try again later.",
                    "timestamp", String.valueOf(System.currentTimeMillis())
            ));
        }
        
        log.error("Database access error: {}", ex.getMessage(), ex);
        return ResponseEntity.internalServerError().body(Map.of(
                "error", "Database error",
                "message", "An error occurred while accessing the database",
                "timestamp", String.valueOf(System.currentTimeMillis())
        ));
    }

    // ==================== EXTERNAL API EXCEPTIONS ====================

    @ExceptionHandler(HttpClientErrorException.class)
    public ResponseEntity<Map<String, String>> handleHttpClientError(HttpClientErrorException ex) {
        String responseBody = ex.getResponseBodyAsString();
        
        // Log specific OAuth errors (Error 190 = token expired)
        if (responseBody.contains("190")) {
            log.error("Meta OAuth error 190 (token expired or invalid): {}", responseBody);
        } else {
            log.warn("HTTP client error from external API: status={}, body={}", ex.getStatusCode(), responseBody);
        }
        
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of(
                "error", "External API client error",
                "message", ex.getStatusText(),
                "timestamp", String.valueOf(System.currentTimeMillis())
        ));
    }

    @ExceptionHandler(HttpServerErrorException.class)
    public ResponseEntity<Map<String, String>> handleHttpServerError(HttpServerErrorException ex) {
        String responseBody = ex.getResponseBodyAsString();
        log.error("HTTP server error from external API: status={}, body={}", ex.getStatusCode(), responseBody, ex);
        
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of(
                "error", "External API server error",
                "message", "The external API returned a server error. Please try again later.",
                "timestamp", String.valueOf(System.currentTimeMillis())
        ));
    }

    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<Map<String, String>> handleRestClientError(RestClientResponseException ex) {
        String responseBody = ex.getResponseBodyAsString();
        log.error("External API request failed: status={}, body={}", ex.getStatusCode(), responseBody, ex);
        
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of(
                "error", "External API request failed",
                "message", ex.getStatusText(),
                "timestamp", String.valueOf(System.currentTimeMillis())
        ));
    }

    // ==================== GENERIC EXCEPTION ====================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneric(Exception ex) {
        log.error("Unhandled exception", ex);
        
        return ResponseEntity.internalServerError().body(Map.of(
                "error", "Internal server error",
                "message", "An unexpected error occurred. Please contact support if the problem persists.",
                "timestamp", String.valueOf(System.currentTimeMillis())
        ));
    }
}
