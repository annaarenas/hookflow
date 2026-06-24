package com.hookflow.app.dto;

import java.time.LocalDateTime;

public record AutomationLogResponse(
        Long id,
        String instagramUserId,
        String username,
        String postId,
        String keywordTriggered,
        String messageSent,
        LocalDateTime timestamp,
        boolean success,
        String errorMessage
) {
}
