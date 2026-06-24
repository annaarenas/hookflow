package com.hookflow.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConnectedAccountRequest(
        @NotBlank @Size(max = 64) String instagramUserId,
        @Size(max = 255) String username,
        @NotBlank @Size(max = 2000) String accessToken
) {
}
