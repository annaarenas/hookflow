package com.hookflow.app.controller;

import com.hookflow.app.dto.ConnectedAccountRequest;
import com.hookflow.app.dto.ConnectedAccountResponse;
import com.hookflow.app.service.ConnectedAccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
public class ConnectedAccountController {

    private final ConnectedAccountService connectedAccountService;

    @GetMapping
    public ResponseEntity<List<ConnectedAccountResponse>> listActiveAccounts() {
        return ResponseEntity.ok(connectedAccountService.findActiveAccounts());
    }

    @PostMapping
    public ResponseEntity<ConnectedAccountResponse> upsertAccount(
            @Valid @RequestBody ConnectedAccountRequest request) {
        ConnectedAccountResponse account = connectedAccountService.upsert(request);
        return ResponseEntity.created(URI.create("/api/v1/accounts/" + account.id())).body(account);
    }
}
