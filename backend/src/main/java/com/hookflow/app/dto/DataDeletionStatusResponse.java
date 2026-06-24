package com.hookflow.app.dto;

import com.hookflow.app.model.DeletionStatus;

import java.time.LocalDateTime;

public record DataDeletionStatusResponse(
        String confirmationCode,
        DeletionStatus status,
        LocalDateTime requestedAt,
        LocalDateTime completedAt,
        String message
) {
}
