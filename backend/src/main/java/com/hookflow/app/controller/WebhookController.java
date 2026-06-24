package com.hookflow.app.controller;

import tools.jackson.databind.ObjectMapper;
import com.hookflow.app.dto.InstagramWebhookDto;
import com.hookflow.app.exception.InvalidWebhookSignatureException;
import com.hookflow.app.service.AutomationService;
import com.hookflow.app.util.MetaWebhookSignatureValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST endpoint for Instagram webhook handling and verification.
 * Receives notifications from Meta's Instagram Graph API when users comment on posts.
 */
@RestController
@RequestMapping("/api/v1/webhook")
@RequiredArgsConstructor
@Slf4j
public class WebhookController {

    @Value("${meta.webhook.verify-token}")
    private String webhookVerifyToken;

    private final AutomationService automationService;
    private final MetaWebhookSignatureValidator webhookSignatureValidator;
    private final ObjectMapper objectMapper;

    /**
     * GET endpoint for webhook verification.
     * Meta sends a challenge during webhook subscription - we echo it back with the verify token.
     * This is required by Meta to verify we own this webhook endpoint.
     *
     * @param mode Should be "subscribe"
     * @param token The verify token Meta sends (must match meta.webhook.verify-token)
     * @param challenge The challenge string to echo back
     * @return 200 OK with challenge if token is valid, 403 Forbidden otherwise
     */
    @GetMapping
    public ResponseEntity<String> verificarWebhook(
            @RequestParam("hub.mode") String mode,
            @RequestParam("hub.verify_token") String token,
            @RequestParam("hub.challenge") String challenge) {

        if ("subscribe".equals(mode) && webhookVerifyToken.equals(token)) {
            log.info("Webhook verification successful from Meta");
            return ResponseEntity.ok(challenge);
        }

        log.warn("Webhook verification failed: invalid token or mode={}", mode);
        return ResponseEntity.status(403).body("Invalid verification token");
    }

    /**
     * POST endpoint for receiving webhook notifications from Meta.
     * Validates signature, parses payload, and processes comment notifications.
     * Always returns 200 OK to acknowledge receipt to Meta, even if processing fails.
     *
     * @param rawBody The raw request body (JSON payload)
     * @param signature The X-Hub-Signature-256 header for validation
     * @return 200 OK (immediate acknowledgment to Meta)
     */
    @PostMapping
    public ResponseEntity<Void> recibirNotificacionInstagram(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature) {

        // Validate webhook signature (required for security)
        webhookSignatureValidator.validate(rawBody, signature);

        // Parse JSON payload
        InstagramWebhookDto payload;
        try {
            payload = objectMapper.readValue(rawBody, InstagramWebhookDto.class);
            log.debug("Webhook payload parsed successfully");
        } catch (Exception ex) {
            log.error("Failed to parse webhook JSON payload: {}", ex.getMessage(), ex);
            // Return 200 to Meta but don't process invalid payloads
            return ResponseEntity.ok().build();
        }

        // Validate basic payload structure
        if (payload == null || payload.entry() == null || payload.entry().isEmpty()) {
            log.debug("Webhook payload has no entries, ignoring");
            return ResponseEntity.ok().build();
        }

        try {
            processWebhookPayload(payload);
        } catch (Exception ex) {
            log.error("Error processing webhook payload: {}", ex.getMessage(), ex);
            // Still return 200 to prevent Meta from retrying
        }

        return ResponseEntity.ok().build();
    }

    /**
     * Process the webhook payload and extract comment notifications.
     * Handles multiple changes within a single webhook entry.
     */
    private void processWebhookPayload(InstagramWebhookDto payload) {
        for (InstagramWebhookDto.Entry entry : payload.entry()) {
            if (entry == null || entry.changes() == null || entry.changes().isEmpty()) {
                continue;
            }

            for (InstagramWebhookDto.Change change : entry.changes()) {
                if (change == null) {
                    continue;
                }

                // Only process comment field changes
                if (!"comments".equals(change.field())) {
                    log.debug("Ignoring webhook for field type: {}", change.field());
                    continue;
                }

                processCommentNotification(change);
            }
        }
    }

    /**
     * Process a single comment notification.
     * Validates all required fields are present before passing to AutomationService.
     */
    private void processCommentNotification(InstagramWebhookDto.Change change) {
        InstagramWebhookDto.Value commentData = change.value();

        // Validate required fields
        if (commentData == null) {
            log.warn("Comment notification has null value object");
            return;
        }

        if (commentData.media() == null || commentData.media().id() == null) {
            log.warn("Comment notification missing media or media.id");
            return;
        }

        if (commentData.from() == null || commentData.from().id() == null) {
            log.warn("Comment notification missing from or from.id");
            return;
        }

        if (commentData.text() == null || commentData.text().isBlank()) {
            log.debug("Comment notification has empty text, ignoring");
            return;
        }

        if (commentData.id() == null) {
            log.warn("Comment notification missing comment id");
            return;
        }

        // All validations passed - process the comment
        log.info("Processing comment: id={}, media={}, user={}", 
                 commentData.id(), commentData.media().id(), commentData.from().id());

        try {
            automationService.procesarComentario(
                    commentData.media().id(),
                    commentData.text(),
                    commentData.from().id(),
                    commentData.from().username(),
                    commentData.id()
            );
        } catch (Exception ex) {
            // Don't let processing errors propagate - log and continue
            log.error("Error processing comment {}: {}", commentData.id(), ex.getMessage(), ex);
        }
    }
}
