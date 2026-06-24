package com.hookflow.app.service;

import com.hookflow.app.dto.ConnectedAccountRequest;
import com.hookflow.app.dto.ConnectedAccountResponse;
import com.hookflow.app.model.ConnectedInstagramAccount;
import com.hookflow.app.repository.ConnectedInstagramAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ConnectedAccountService {

    private final ConnectedInstagramAccountRepository connectedAccountRepository;

    @Transactional(readOnly = true)
    public List<ConnectedAccountResponse> findActiveAccounts() {
        return connectedAccountRepository.findAll().stream()
                .filter(ConnectedInstagramAccount::isActive)
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ConnectedAccountResponse upsert(ConnectedAccountRequest request) {
        ConnectedInstagramAccount account = connectedAccountRepository
                .findByInstagramUserId(request.instagramUserId())
                .orElseGet(() -> ConnectedInstagramAccount.builder()
                        .instagramUserId(request.instagramUserId())
                        .connectedAt(LocalDateTime.now())
                        .build());

        account.setUsername(request.username());
        account.setAccessToken(request.accessToken());
        account.setActive(true);
        account.setDeactivatedAt(null);

        return toResponse(connectedAccountRepository.save(account));
    }

    private ConnectedAccountResponse toResponse(ConnectedInstagramAccount account) {
        return new ConnectedAccountResponse(
                account.getId(),
                account.getInstagramUserId(),
                account.getUsername(),
                account.isActive(),
                account.getConnectedAt(),
                account.getDeactivatedAt()
        );
    }
}
