package com.hookflow.app.service;

import com.hookflow.app.dto.DataDeletionStatusResponse;
import com.hookflow.app.dto.MetaSignedRequestPayload;
import com.hookflow.app.exception.ResourceNotFoundException;
import com.hookflow.app.model.ConnectedInstagramAccount;
import com.hookflow.app.model.DataDeletionRequest;
import com.hookflow.app.model.DeletionStatus;
import com.hookflow.app.repository.AutomationLogRepository;
import com.hookflow.app.repository.ConnectedInstagramAccountRepository;
import com.hookflow.app.repository.DataDeletionRequestRepository;
import com.hookflow.app.util.MetaSignedRequestDecoder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MetaComplianceService {

    private final MetaSignedRequestDecoder signedRequestDecoder;
    private final ConnectedInstagramAccountRepository connectedAccountRepository;
    private final DataDeletionRequestRepository dataDeletionRequestRepository;
    private final AutomationLogRepository automationLogRepository;

    @Value("${meta.app.secret:}")
    private String appSecret;

    @Value("${meta.data-deletion.status-url}")
    private String dataDeletionStatusUrl;

    @Transactional
    public void processDeauthorize(String signedRequest) {
        MetaSignedRequestPayload payload = signedRequestDecoder.decode(signedRequest, appSecret);
        log.warn("Deauthorize callback for Meta user_id={}", payload.userId());

        connectedAccountRepository.findByInstagramUserId(payload.userId())
                .ifPresentOrElse(
                        this::deactivateAccount,
                        () -> log.info("No connected account found for deauthorized user_id={}", payload.userId())
                );
    }

    @Transactional
    public Map<String, String> processDataDeletion(String signedRequest) {
        MetaSignedRequestPayload payload = signedRequestDecoder.decode(signedRequest, appSecret);
        String confirmationCode = generateConfirmationCode();

        DataDeletionRequest deletionRequest = DataDeletionRequest.builder()
                .confirmationCode(confirmationCode)
                .metaUserId(payload.userId())
                .status(DeletionStatus.IN_PROGRESS)
                .requestedAt(LocalDateTime.now())
                .build();
        dataDeletionRequestRepository.save(deletionRequest);

        try {
            executeUserDataDeletion(payload.userId());
            deletionRequest.setStatus(DeletionStatus.COMPLETED);
            deletionRequest.setCompletedAt(LocalDateTime.now());
            dataDeletionRequestRepository.save(deletionRequest);
        } catch (Exception ex) {
            log.error("Data deletion failed for user_id={}", payload.userId(), ex);
            deletionRequest.setStatus(DeletionStatus.FAILED);
            deletionRequest.setErrorMessage(ex.getMessage());
            deletionRequest.setCompletedAt(LocalDateTime.now());
            dataDeletionRequestRepository.save(deletionRequest);
        }

        return Map.of(
                "url", dataDeletionStatusUrl + "?code=" + confirmationCode,
                "confirmation_code", confirmationCode
        );
    }

    @Transactional(readOnly = true)
    public DataDeletionStatusResponse getDeletionStatus(String confirmationCode) {
        DataDeletionRequest request = dataDeletionRequestRepository.findByConfirmationCode(confirmationCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No data deletion request found for code: " + confirmationCode));

        String message = switch (request.getStatus()) {
            case PENDING, IN_PROGRESS -> "Your data deletion request is being processed.";
            case COMPLETED -> "Your data has been deleted from HookFlow.";
            case FAILED -> "Your data deletion request could not be completed. Please contact support.";
        };

        return new DataDeletionStatusResponse(
                request.getConfirmationCode(),
                request.getStatus(),
                request.getRequestedAt(),
                request.getCompletedAt(),
                message
        );
    }

    private void executeUserDataDeletion(String metaUserId) {
        automationLogRepository.deleteByInstagramUserId(metaUserId);

        connectedAccountRepository.findByInstagramUserId(metaUserId)
                .ifPresent(account -> {
                    account.setAccessToken(null);
                    deactivateAccount(account);
                });

        log.info("User data deleted for meta user_id={}", metaUserId);
    }

    private void deactivateAccount(ConnectedInstagramAccount account) {
        account.setActive(false);
        account.setAccessToken(null);
        account.setDeactivatedAt(LocalDateTime.now());
        connectedAccountRepository.save(account);
        log.info("Account deactivated for instagram_user_id={}", account.getInstagramUserId());
    }

    private String generateConfirmationCode() {
        return "DEL-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
