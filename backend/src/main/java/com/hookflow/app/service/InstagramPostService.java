package com.hookflow.app.service;

import com.hookflow.app.dto.InstagramPostRequest;
import com.hookflow.app.dto.InstagramPostResponse;
import com.hookflow.app.exception.ResourceNotFoundException;
import com.hookflow.app.model.InstagramPost;
import com.hookflow.app.repository.InstagramPostRepository;
import com.hookflow.app.repository.AutomationRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InstagramPostService {

    private final InstagramPostRepository instagramPostRepository;
    private final AutomationRuleRepository automationRuleRepository;

    @Transactional(readOnly = true)
    public List<InstagramPostResponse> findAll() {
        return instagramPostRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public InstagramPostResponse findById(Long id) {
        return toResponse(findPost(id));
    }

    @Transactional
    public InstagramPostResponse create(InstagramPostRequest request) {
        instagramPostRepository.findByInstagramMediaId(request.instagramMediaId())
                .ifPresent(post -> {
                    throw new IllegalArgumentException(
                            "Instagram post already exists with media id: " + request.instagramMediaId());
                });

        InstagramPost post = InstagramPost.builder()
                .instagramMediaId(request.instagramMediaId().trim())
                .thumbnailUrl(request.thumbnailUrl())
                .caption(request.caption())
                .build();

        return toResponse(instagramPostRepository.save(post));
    }

    @Transactional
    public InstagramPostResponse update(Long id, InstagramPostRequest request) {
        InstagramPost post = findPost(id);

        instagramPostRepository.findByInstagramMediaId(request.instagramMediaId())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException(
                            "Instagram post already exists with media id: " + request.instagramMediaId());
                });

        post.setInstagramMediaId(request.instagramMediaId().trim());
        post.setThumbnailUrl(request.thumbnailUrl());
        post.setCaption(request.caption());

        return toResponse(instagramPostRepository.save(post));
    }

    @Transactional
    public void delete(Long id) {
        InstagramPost post = findPost(id);
        instagramPostRepository.delete(post);
    }

    private InstagramPost findPost(Long id) {
        return instagramPostRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Instagram post not found: " + id));
    }

    private InstagramPostResponse toResponse(InstagramPost post) {
        long ruleCount = automationRuleRepository.countByInstagramPost_Id(post.getId());
        return new InstagramPostResponse(
                post.getId(),
                post.getInstagramMediaId(),
                post.getThumbnailUrl(),
                post.getCaption(),
                (int) ruleCount
        );
    }
}
