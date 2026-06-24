package com.hookflow.app.repository;

import com.hookflow.app.model.AutomationRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AutomationRuleRepository extends JpaRepository<AutomationRule, Long> {

    List<AutomationRule> findByInstagramPost_InstagramMediaId(String instagramMediaId);

    List<AutomationRule> findByInstagramPost_Id(Long instagramPostId);

    long countByInstagramPost_Id(Long instagramPostId);
}
