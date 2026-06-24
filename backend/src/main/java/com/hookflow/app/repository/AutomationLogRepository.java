package com.hookflow.app.repository;

import com.hookflow.app.model.AutomationLog;
import com.hookflow.app.repository.AutomationLogRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AutomationLogRepository extends JpaRepository<AutomationLog, Long> {
    List<AutomationLog> findByInstagramUserIdOrderByTimestampDesc(String instagramUserId);

    List<AutomationLog> findAllByOrderByTimestampDesc();

    void deleteByInstagramUserId(String instagramUserId);
}