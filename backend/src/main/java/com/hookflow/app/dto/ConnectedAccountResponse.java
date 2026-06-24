package com.hookflow.app.dto;

import java.time.LocalDateTime;

public record ConnectedAccountResponse(
        Long id,
        String instagramUserId,
        String username,
        boolean active,
        LocalDateTime connectedAt,
        LocalDateTime deactivatedAt
) {
}
