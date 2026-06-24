package com.hookflow.app.service;

import com.hookflow.app.dto.InstagramPostRequest;
import com.hookflow.app.dto.InstagramPostResponse;
import com.hookflow.app.repository.AutomationRuleRepository;
import com.hookflow.app.repository.InstagramPostRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InstagramPostServiceTest {

    @Autowired
    private InstagramPostService instagramPostService;

    @Autowired
    private InstagramPostRepository instagramPostRepository;

    @Autowired
    private AutomationRuleRepository automationRuleRepository;

    @Test
    void createAndFindPost() {
        InstagramPostResponse created = instagramPostService.create(
                new InstagramPostRequest("media-123", "https://img.test/thumb.jpg", "Test caption"));

        assertNotNull(created.id());
        assertEquals("media-123", created.instagramMediaId());
        assertEquals(0, created.ruleCount());

        InstagramPostResponse found = instagramPostService.findById(created.id());
        assertEquals(created.instagramMediaId(), found.instagramMediaId());
    }
}
