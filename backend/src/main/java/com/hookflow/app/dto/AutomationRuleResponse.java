package com.hookflow.app.dto;

public record AutomationRuleResponse(
        Long id,
        Long instagramPostId,
        String instagramMediaId,
        String keyword,
        String publicReply,
        String privateMessage,
        boolean active
) {
}
