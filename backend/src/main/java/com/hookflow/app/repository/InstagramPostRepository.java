package com.hookflow.app.repository;

import com.hookflow.app.model.InstagramPost;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface InstagramPostRepository extends JpaRepository<InstagramPost, Long> {
    // Buscaremos el post usando el ID que nos manda Meta
    Optional<InstagramPost> findByInstagramMediaId(String instagramMediaId);
}