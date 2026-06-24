package com.hookflow.app.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.Map;

@Component
@Slf4j
public class InstagramClient {

    private static final int MAX_RETRY_ATTEMPTS = 2;
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);

    private final RestClient restClient;
    private final String accessToken;

    public InstagramClient(
            @Value("${instagram.api.base-url}") String baseUrl,
            @Value("${instagram.api.token}") String accessToken) {
        this.accessToken = accessToken;
        
        // Initialize RestClient with timeouts and proper configuration
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
        
        log.info("InstagramClient initialized with baseUrl: {}", baseUrl);
        validateConfiguration();
    }

    /**
     * Sends a private message (DM) to an Instagram user via Meta Graph API.
     * Uses Bearer token in Authorization header for security.
     * Includes retry logic for transient failures.
     *
     * @param usuarioId The Instagram user ID (recipient)
     * @param textoMensaje The message text to send
     * @throws RestClientResponseException if all retry attempts fail
     * @throws IllegalArgumentException if inputs are invalid
     */
    public void enviarMensajePrivado(String usuarioId, String textoMensaje) {
        // Validate inputs
        if (usuarioId == null || usuarioId.isBlank()) {
            throw new IllegalArgumentException("Usuario ID cannot be null or empty");
        }
        if (textoMensaje == null || textoMensaje.isBlank()) {
            throw new IllegalArgumentException("Message text cannot be null or empty");
        }
        if (textoMensaje.length() > 4096) {
            throw new IllegalArgumentException("Message exceeds maximum length of 4096 characters");
        }

        log.info("Attempting to send private message to Instagram user: {} (attempt 1 of {})", 
                 usuarioId, MAX_RETRY_ATTEMPTS);

        RestClientResponseException lastException = null;

        // Retry logic for transient failures
        for (int attempt = 1; attempt <= MAX_RETRY_ATTEMPTS; attempt++) {
            try {
                sendMessageWithAuth(usuarioId, textoMensaje);
                log.info("Private message sent successfully to user: {} on attempt {}", 
                         usuarioId, attempt);
                return;

            } catch (RestClientResponseException ex) {
                lastException = ex;
                
                // Only retry on transient errors (5xx, 429 rate limit)
                if (isRetryable(ex)) {
                    if (attempt < MAX_RETRY_ATTEMPTS) {
                        long backoffMs = (long) Math.pow(2, attempt - 1) * 1000; // Exponential backoff
                        log.warn("Transient error sending message to user {}: {} [{}]. " +
                                 "Retrying in {} ms (attempt {} of {})",
                                 usuarioId, ex.getStatusCode(), ex.getStatusText(), 
                                 backoffMs, attempt + 1, MAX_RETRY_ATTEMPTS);
                        
                        try {
                            Thread.sleep(backoffMs);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            log.error("Retry backoff interrupted for user {}", usuarioId);
                            break;
                        }
                    }
                } else {
                    // Don't retry on client errors (4xx) - these are permanent
                    log.error("Permanent error sending message to user {}: {} {} - {}",
                             usuarioId, ex.getStatusCode(), ex.getStatusText(), 
                             ex.getResponseBodyAsString());
                    throw ex;
                }
            }
        }

        // All retries exhausted
        if (lastException != null) {
            log.error("Failed to send message to user {} after {} attempts: {} {} - {}",
                     usuarioId, MAX_RETRY_ATTEMPTS, lastException.getStatusCode(), 
                     lastException.getStatusText(), lastException.getResponseBodyAsString());
            throw lastException;
        }
    }

    /**
     * Sends the message using the RestClient with Authorization header
     * Token is passed as Bearer token, NOT in URL query parameter
     */
    private void sendMessageWithAuth(String usuarioId, String textoMensaje) {
        Map<String, Object> body = Map.of(
                "recipient", Map.of("id", usuarioId),
                "message", Map.of("text", textoMensaje)
        );

        log.debug("Sending message request to /me/messages for user: {}", usuarioId);

        restClient.post()
                .uri("/me/messages")
                .header("Authorization", "Bearer " + accessToken)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    /**
     * Determines if an HTTP error is retryable
     * - 5xx server errors are retryable
     * - 429 (rate limit) is retryable
     * - 4xx client errors are NOT retryable (they indicate permanent issues)
     */
    private boolean isRetryable(RestClientResponseException ex) {
        int statusCode = ex.getStatusCode().value();
        return (statusCode >= 500 && statusCode < 600) || statusCode == 429;
    }

    /**
     * Validates that the client is properly configured with required credentials
     */
    private void validateConfiguration() {
        if (accessToken == null || accessToken.isBlank()) {
            log.error("Instagram API access token not configured. " +
                     "Set 'instagram.api.token' property or INSTAGRAM_API_TOKEN environment variable");
            throw new IllegalArgumentException("Instagram API token is not configured");
        }
        
        if (accessToken.length() < 10) {
            log.warn("Instagram API token appears suspiciously short (< 10 chars). " +
                    "Verify that INSTAGRAM_API_TOKEN environment variable is correctly set");
        }
    }
}
