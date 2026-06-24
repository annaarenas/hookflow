package com.hookflow.app.service;

import com.hookflow.app.dto.AutomationLogResponse;
import com.hookflow.app.model.AutomationLog;
import com.hookflow.app.repository.AutomationLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AutomationLogService {

    private final AutomationLogRepository automationLogRepository;

    @Transactional(readOnly = true)
    public List<AutomationLogResponse> findAll(String instagramUserId) {
        List<AutomationLog> logs = instagramUserId == null || instagramUserId.isBlank()
                ? automationLogRepository.findAllByOrderByTimestampDesc()
                : automationLogRepository.findByInstagramUserIdOrderByTimestampDesc(instagramUserId);

        return logs.stream().map(this::toResponse).toList();
    }

    private AutomationLogResponse toResponse(AutomationLog log) {
        return new AutomationLogResponse(
                log.getId(),
                log.getInstagramUserId(),
                log.getUsername(),
                log.getPostId(),
                log.getKeywordTriggered(),
                log.getMessageSent(),
                log.getTimestamp(),
                log.isSuccess(),
                log.getErrorMessage()
        );
    }
}
