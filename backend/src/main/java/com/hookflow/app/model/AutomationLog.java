package com.hookflow.app.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "automation_logs")
@Getter
@Setter
@NoArgsConstructor
public class AutomationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "instagram_user_id", nullable = false, columnDefinition = "VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")
    private String instagramUserId;

    @Column(nullable = false, columnDefinition = "VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")
    private String username;

    @Column(name = "post_id", nullable = false, columnDefinition = "VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")
    private String postId;

    @Column(name = "keyword_triggered", nullable = false, columnDefinition = "VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")
    private String keywordTriggered;

    @Column(name = "message_sent", columnDefinition = "TEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")
    private String messageSent;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Column(nullable = false)
    private boolean success;

    @Column(name = "error_message", columnDefinition = "TEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")
    private String errorMessage;

    public AutomationLog(String instagramUserId, String username, String postId,
                         String keywordTriggered, String messageSent,
                         boolean success, String errorMessage) {
        this.instagramUserId = instagramUserId;
        this.username = username;
        this.postId = postId;
        this.keywordTriggered = keywordTriggered;
        this.messageSent = messageSent;
        this.timestamp = LocalDateTime.now();
        this.success = success;
        this.errorMessage = errorMessage;
    }
}
