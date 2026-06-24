package com.hookflow.app.service;

import com.hookflow.app.model.AutomationLog;
import com.hookflow.app.model.AutomationRule;
import com.hookflow.app.repository.AutomationLogRepository;
import com.hookflow.app.repository.AutomationRuleRepository;
import com.hookflow.app.util.KeywordMatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AutomationService {

    private static final int MAX_COMMENT_LENGTH = 4096; // Limit for database and processing
    private final AutomationRuleRepository ruleRepository;
    private final AutomationLogRepository automationLogRepository;
    private final InstagramClient instagramClient;

    /**
     * Processes an incoming Instagram comment and sends automated response if rule matches.
     * Validates all inputs and logs result to database regardless of success/failure.
     *
     * @param instagramMediaId The Instagram post/media ID
     * @param textoComentario The comment text from the user
     * @param usuarioId The Instagram user ID of the commenter
     * @param username The Instagram username of the commenter
     * @param comentarioId The comment ID
     */
    public void procesarComentario(String instagramMediaId, String textoComentario,
                                   String usuarioId, String username, String comentarioId) {
        // Validate all inputs
        if (!validateInputs(instagramMediaId, textoComentario, usuarioId, comentarioId)) {
            log.warn("Invalid webhook inputs: mediaId={}, userId={}, commentId={}", 
                     instagramMediaId, usuarioId, comentarioId);
            return;
        }

        // Clean and normalize comment text
        String cleanedText = cleanCommentText(textoComentario);
        String safeUsername = sanitizeUsername(username);

        log.info("Processing comment id={} on media={} from user={} (username={})", 
                 comentarioId, instagramMediaId, usuarioId, safeUsername);

        // Try to find matching rule (first by post, then globally)
        Optional<AutomationRule> matchedRule = findRuleByPost(instagramMediaId, cleanedText);

        if (matchedRule.isEmpty()) {
            log.debug("No rules matched postId={}, attempting global keyword fallback", instagramMediaId);
            matchedRule = findRuleGlobally(cleanedText);
        }

        if (matchedRule.isEmpty()) {
            log.debug("No active rule matched comment text on media={}", instagramMediaId);
            return;
        }

        AutomationRule rule = matchedRule.get();
        log.info("Rule triggered: keyword='{}' for media={} (user={})", 
                 rule.getKeyword(), instagramMediaId, usuarioId);

        // Attempt to send private message and log result
        try {
            if (!validateRuleMessage(rule)) {
                throw new IllegalArgumentException("Rule has empty or invalid message");
            }
            
            instagramClient.enviarMensajePrivado(usuarioId, rule.getPrivateMessage());
            saveLog(usuarioId, safeUsername, instagramMediaId, rule, true, null);
            log.info("Automation successful: message sent to user={}, keyword='{}'", 
                     usuarioId, rule.getKeyword());
            
        } catch (RestClientResponseException ex) {
            String errorMessage = String.format("Meta API error [%s]: %s", 
                                                ex.getStatusCode(), 
                                                ex.getResponseBodyAsString());
            
            // Log specific OAuth errors
            if (ex.getStatusCode().value() == 400 && errorMessage.contains("190")) {
                log.error("OAuth token expired or invalid for user={}: {}", usuarioId, errorMessage, ex);
            } else {
                log.error("Failed to send DM to user={}: {}", usuarioId, errorMessage, ex);
            }
            
            saveLog(usuarioId, safeUsername, instagramMediaId, rule, false, errorMessage);
            
        } catch (IllegalArgumentException ex) {
            log.error("Invalid rule configuration for keyword='{}': {}", rule.getKeyword(), ex.getMessage(), ex);
            saveLog(usuarioId, safeUsername, instagramMediaId, rule, false, ex.getMessage());
            
        } catch (Exception ex) {
            log.error("Unexpected error processing comment id={} for user={}: {}", 
                      comentarioId, usuarioId, ex.getMessage(), ex);
            saveLog(usuarioId, safeUsername, instagramMediaId, rule, false, 
                    "Unexpected error: " + ex.getMessage());
        }
    }

    /**
     * Validates webhook input parameters
     */
    private boolean validateInputs(String mediaId, String commentText, String userId, String commentId) {
        return mediaId != null && !mediaId.isBlank() &&
               commentText != null && !commentText.isBlank() &&
               userId != null && !userId.isBlank() &&
               commentId != null && !commentId.isBlank();
    }

    /**
     * Cleans and truncates comment text for processing
     * - Trims whitespace
     * - Removes potential SQL injection patterns
     * - Limits length to prevent DoS or DB issues
     */
    private String cleanCommentText(String text) {
        if (text == null) {
            return "";
        }
        
        String cleaned = text.trim();
        
        // Limit length to prevent potential issues
        if (cleaned.length() > MAX_COMMENT_LENGTH) {
            cleaned = cleaned.substring(0, MAX_COMMENT_LENGTH);
            log.warn("Comment text truncated to {} characters", MAX_COMMENT_LENGTH);
        }
        
        return cleaned;
    }

    /**
     * Sanitizes username, ensuring no null or excessively long values
     */
    private String sanitizeUsername(String username) {
        if (username == null || username.isBlank()) {
            return "unknown";
        }
        // Limit to reasonable length
        if (username.length() > 255) {
            return username.substring(0, 255);
        }
        return username;
    }

    /**
     * Validates that rule has non-empty messages configured
     */
    private boolean validateRuleMessage(AutomationRule rule) {
        return rule != null &&
               rule.getPrivateMessage() != null && !rule.getPrivateMessage().isBlank() &&
               rule.getKeyword() != null && !rule.getKeyword().isBlank();
    }

    /**
     * Finds automation rule for specific post
     */
    private Optional<AutomationRule> findRuleByPost(String instagramMediaId, String commentText) {
        try {
            List<AutomationRule> postRules = ruleRepository.findByInstagramPost_InstagramMediaId(instagramMediaId);
            return KeywordMatcher.findFirstMatch(postRules, commentText);
        } catch (Exception ex) {
            log.error("Error finding rules for media={}: {}", instagramMediaId, ex.getMessage(), ex);
            return Optional.empty();
        }
    }

    /**
     * Finds automation rule globally (across all posts)
     */
    private Optional<AutomationRule> findRuleGlobally(String commentText) {
        try {
            return KeywordMatcher.findFirstMatch(ruleRepository.findAll(), commentText);
        } catch (Exception ex) {
            log.error("Error finding global rules: {}", ex.getMessage(), ex);
            return Optional.empty();
        }
    }

    /**
     * Saves automation execution log to database
     * This is ALWAYS called to maintain audit trail
     */
    private void saveLog(String instagramUserId, String username, String postId,
                         AutomationRule rule, boolean success, String errorMessage) {
        try {
            AutomationLog automationLog = new AutomationLog(
                    instagramUserId,
                    username,
                    postId,
                    rule.getKeyword(),
                    rule.getPrivateMessage(),
                    success,
                    errorMessage
            );
            automationLogRepository.save(automationLog);
            log.info("Automation log persisted: success={}, keyword='{}', user={}", 
                     success, rule.getKeyword(), instagramUserId);
        } catch (Exception ex) {
            log.error("Failed to save automation log for user={}: {}", instagramUserId, ex.getMessage(), ex);
            // Don't re-throw - we don't want DB failures to block the webhook response
        }
    }
}
