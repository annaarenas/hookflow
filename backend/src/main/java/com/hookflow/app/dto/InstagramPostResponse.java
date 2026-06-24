package com.hookflow.app.dto;

import java.util.List;

public record InstagramPostResponse(
        Long id,
        String instagramMediaId,
        String thumbnailUrl,
        String caption,
        int ruleCount
) {
}
