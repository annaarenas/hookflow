package com.hookflow.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AutomationRuleRequest(
        @NotNull Long instagramPostId,
        @NotBlank @Size(max = 100) String keyword,
        @NotBlank @Size(max = 500) String publicReply,
        @NotBlank @Size(max = 1000) String privateMessage,
        Boolean active
) {
}
