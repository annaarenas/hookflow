package com.hookflow.app.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "automation_rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AutomationRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "instagram_post_id", nullable = false)
    private InstagramPost instagramPost;

    // La palabra clave que buscamos (ej: "INFO", "PRECIO")
    @Column(nullable = false, columnDefinition = "VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")
    private String keyword;

    // El comentario público que dejará tu bot
    @Column(name = "public_reply", nullable = false, columnDefinition = "TEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")
    private String publicReply;

    // El mensaje privado (DM) que enviará tu bot
    @Column(name = "private_message", nullable = false, length = 1000, columnDefinition = "VARCHAR(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")
    private String privateMessage;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;
}