package com.hookflow.app.controller;

import com.hookflow.app.dto.AutomationRuleRequest;
import com.hookflow.app.dto.AutomationRuleResponse;
import com.hookflow.app.service.AutomationRuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/automation/rules")
@RequiredArgsConstructor
public class AutomationRuleController {

    private final AutomationRuleService automationRuleService;

    @GetMapping
    public ResponseEntity<List<AutomationRuleResponse>> listRules(
            @RequestParam(required = false) Long postId) {
        if (postId != null) {
            return ResponseEntity.ok(automationRuleService.findByPostId(postId));
        }
        return ResponseEntity.ok(automationRuleService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AutomationRuleResponse> getRule(@PathVariable Long id) {
        return ResponseEntity.ok(automationRuleService.findById(id));
    }

    @PostMapping
    public ResponseEntity<AutomationRuleResponse> createRule(@Valid @RequestBody AutomationRuleRequest request) {
        AutomationRuleResponse created = automationRuleService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/automation/rules/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<AutomationRuleResponse> updateRule(
            @PathVariable Long id,
            @Valid @RequestBody AutomationRuleRequest request) {
        return ResponseEntity.ok(automationRuleService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRule(@PathVariable Long id) {
        automationRuleService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
