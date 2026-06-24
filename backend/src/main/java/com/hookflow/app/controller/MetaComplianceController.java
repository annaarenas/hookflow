package com.hookflow.app.controller;

import com.hookflow.app.service.MetaComplianceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/meta")
@RequiredArgsConstructor
public class MetaComplianceController {

    private final MetaComplianceService metaComplianceService;

    @PostMapping("/deauthorize")
    public ResponseEntity<Map<String, String>> handleDeauthorize(
            @RequestParam("signed_request") String signedRequest) {
        metaComplianceService.processDeauthorize(signedRequest);
        return ResponseEntity.ok(Map.of("status", "success"));
    }

    @PostMapping("/data-deletion")
    public ResponseEntity<Map<String, String>> handleDataDeletion(
            @RequestParam("signed_request") String signedRequest) {
        Map<String, String> response = metaComplianceService.processDataDeletion(signedRequest);
        return ResponseEntity.ok(response);
    }
}
