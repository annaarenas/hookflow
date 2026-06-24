package com.hookflow.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InstagramPostRequest(
        @NotBlank @Size(max = 255) String instagramMediaId,
        @Size(max = 1000) String thumbnailUrl,
        @Size(max = 2200) String caption
) {
}
