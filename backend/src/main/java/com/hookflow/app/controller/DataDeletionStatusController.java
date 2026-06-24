package com.hookflow.app.controller;

import com.hookflow.app.dto.DataDeletionStatusResponse;
import com.hookflow.app.service.MetaComplianceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/meta/data-deletion")
@RequiredArgsConstructor
public class DataDeletionStatusController {

    private final MetaComplianceService metaComplianceService;

    @GetMapping("/status")
    public ResponseEntity<DataDeletionStatusResponse> getDeletionStatus(
            @RequestParam("code") String confirmationCode) {
        return ResponseEntity.ok(metaComplianceService.getDeletionStatus(confirmationCode));
    }
}
