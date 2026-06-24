package com.hookflow.app.controller;

import com.hookflow.app.dto.AutomationLogResponse;
import com.hookflow.app.service.AutomationLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/automation/logs")
@RequiredArgsConstructor
public class AutomationLogController {

    private final AutomationLogService automationLogService;

    @GetMapping
    public ResponseEntity<List<AutomationLogResponse>> listLogs(
            @RequestParam(required = false) String instagramUserId) {
        return ResponseEntity.ok(automationLogService.findAll(instagramUserId));
    }
}
