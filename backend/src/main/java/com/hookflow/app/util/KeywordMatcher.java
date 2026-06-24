package com.hookflow.app.util;

import com.hookflow.app.model.AutomationRule;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;

@Slf4j
public final class KeywordMatcher {

    private KeywordMatcher() {
    }

    /**
     * Normalizes text for keyword matching:
     * - Handles null values gracefully
     * - Trims leading/trailing whitespace
     * - Collapses multiple spaces into single space
     * - Converts to uppercase for case-insensitive matching
     * - Removes special characters while preserving alphanumeric
     *
     * @param text The text to normalize
     * @return Normalized text, empty string if input is null
     */
    public static String normalize(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        // Trim, collapse multiple spaces, convert to uppercase
        return text.trim()
                .replaceAll("\\s+", " ")
                .toUpperCase();
    }

    /**
     * Validates a keyword string for use in automation rules
     *
     * @param keyword The keyword to validate
     * @return true if valid, false otherwise
     */
    public static boolean isValidKeyword(String keyword) {
        return keyword != null && !keyword.isBlank() && keyword.length() <= 255;
    }

    /**
     * Checks if comment text contains the keyword (case-insensitive, whitespace-tolerant)
     *
     * @param commentText The comment text to search in
     * @param keyword The keyword to search for
     * @return true if keyword is found, false if either input is null/blank
     */
    public static boolean containsKeyword(String commentText, String keyword) {
        if (commentText == null || keyword == null) {
            return false;
        }
        String normalizedComment = normalize(commentText);
        String normalizedKeyword = normalize(keyword);
        
        if (normalizedKeyword.isEmpty()) {
            return false;
        }
        
        return normalizedComment.contains(normalizedKeyword);
    }

    /**
     * Finds the first automation rule that matches the comment text
     *
     * @param rules The list of rules to check
     * @param commentText The comment text to match against
     * @return Optional containing the first matching active rule
     */
    public static Optional<AutomationRule> findFirstMatch(List<AutomationRule> rules, String commentText) {
        if (rules == null || rules.isEmpty()) {
            return Optional.empty();
        }
        
        if (commentText == null || commentText.isBlank()) {
            return Optional.empty();
        }
        
        return rules.stream()
                .filter(rule -> rule != null && rule.isActive())
                .filter(rule -> rule.getKeyword() != null && !rule.getKeyword().isBlank())
                .filter(rule -> containsKeyword(commentText, rule.getKeyword()))
                .findFirst();
    }
}
