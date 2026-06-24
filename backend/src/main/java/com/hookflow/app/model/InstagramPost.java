package com.hookflow.app.model;

import jakarta.persistence.*;
import lombok.*;
import java.util.List;

@Entity
@Table(name = "instagram_posts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InstagramPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // El ID único e inmutable que Meta le da al post/reel (ej: "123123123")
    @Column(name = "instagram_media_id", unique = true, nullable = false, columnDefinition = "VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")
    private String instagramMediaId;

    @Column(name = "thumbnail_url", length = 1000, columnDefinition = "VARCHAR(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")
    private String thumbnailUrl;

    @Column(columnDefinition = "TEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")
    private String caption;

    // Relación: Un post puede tener varias palabras clave configuradas
    @OneToMany(mappedBy = "instagramPost", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<AutomationRule> rules;
}