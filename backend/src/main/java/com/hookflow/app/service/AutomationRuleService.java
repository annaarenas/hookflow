package com.hookflow.app.service;

import com.hookflow.app.dto.AutomationRuleRequest;
import com.hookflow.app.dto.AutomationRuleResponse;
import com.hookflow.app.exception.ResourceNotFoundException;
import com.hookflow.app.model.AutomationRule;
import com.hookflow.app.model.InstagramPost;
import com.hookflow.app.repository.AutomationRuleRepository;
import com.hookflow.app.repository.InstagramPostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AutomationRuleService {

    private final AutomationRuleRepository automationRuleRepository;
    private final InstagramPostRepository instagramPostRepository;

    @Transactional(readOnly = true)
    public List<AutomationRuleResponse> findAll() {
        return automationRuleRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AutomationRuleResponse> findByPostId(Long postId) {
        InstagramPost post = findPost(postId);
        return automationRuleRepository.findByInstagramPost_Id(post.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AutomationRuleResponse findById(Long id) {
        return toResponse(findRule(id));
    }

    @Transactional
    public AutomationRuleResponse create(AutomationRuleRequest request) {
        InstagramPost post = findPost(request.instagramPostId());

        AutomationRule rule = AutomationRule.builder()
                .instagramPost(post)
                .keyword(request.keyword().trim())
                .publicReply(request.publicReply())
                .privateMessage(request.privateMessage())
                .active(request.active() == null || request.active())
                .build();

        return toResponse(automationRuleRepository.save(rule));
    }

    @Transactional
    public AutomationRuleResponse update(Long id, AutomationRuleRequest request) {
        AutomationRule rule = findRule(id);
        InstagramPost post = findPost(request.instagramPostId());

        rule.setInstagramPost(post);
        rule.setKeyword(request.keyword().trim());
        rule.setPublicReply(request.publicReply());
        rule.setPrivateMessage(request.privateMessage());
        if (request.active() != null) {
            rule.setActive(request.active());
        }

        return toResponse(automationRuleRepository.save(rule));
    }

    @Transactional
    public void delete(Long id) {
        AutomationRule rule = findRule(id);
        automationRuleRepository.delete(rule);
    }

    private AutomationRule findRule(Long id) {
        return automationRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Automation rule not found: " + id));
    }

    private InstagramPost findPost(Long id) {
        return instagramPostRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Instagram post not found: " + id));
    }

    private AutomationRuleResponse toResponse(AutomationRule rule) {
        return new AutomationRuleResponse(
                rule.getId(),
                rule.getInstagramPost().getId(),
                rule.getInstagramPost().getInstagramMediaId(),
                rule.getKeyword(),
                rule.getPublicReply(),
                rule.getPrivateMessage(),
                rule.isActive()
        );
    }
}
