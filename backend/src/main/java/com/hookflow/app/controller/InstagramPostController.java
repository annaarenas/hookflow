package com.hookflow.app.controller;

import com.hookflow.app.dto.InstagramPostRequest;
import com.hookflow.app.dto.InstagramPostResponse;
import com.hookflow.app.service.InstagramPostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/instagram/posts")
@RequiredArgsConstructor
public class InstagramPostController {

    private final InstagramPostService instagramPostService;

    @GetMapping
    public ResponseEntity<List<InstagramPostResponse>> listPosts() {
        return ResponseEntity.ok(instagramPostService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<InstagramPostResponse> getPost(@PathVariable Long id) {
        return ResponseEntity.ok(instagramPostService.findById(id));
    }

    @PostMapping
    public ResponseEntity<InstagramPostResponse> createPost(@Valid @RequestBody InstagramPostRequest request) {
        InstagramPostResponse created = instagramPostService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/instagram/posts/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<InstagramPostResponse> updatePost(
            @PathVariable Long id,
            @Valid @RequestBody InstagramPostRequest request) {
        return ResponseEntity.ok(instagramPostService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable Long id) {
        instagramPostService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
