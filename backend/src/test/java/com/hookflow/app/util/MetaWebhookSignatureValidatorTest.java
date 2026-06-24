package com.hookflow.app.util;

import com.hookflow.app.exception.InvalidWebhookSignatureException;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MetaWebhookSignatureValidatorTest {

    private static final String APP_SECRET = "test-app-secret";

    @Test
    void validateAcceptsMatchingSignature() {
        Environment environment = createMockEnvironment(false);
        MetaWebhookSignatureValidator validator = new MetaWebhookSignatureValidator(APP_SECRET, environment);
        String body = "{\"object\":\"instagram\",\"entry\":[]}";

        validator.validate(body, "sha256=" + hmacSha256Hex(body, APP_SECRET));
    }

    @Test
    void validateRejectsInvalidSignatureInProduction() {
        Environment environment = createMockEnvironment(false);
        MetaWebhookSignatureValidator validator = new MetaWebhookSignatureValidator(APP_SECRET, environment);

        assertThrows(InvalidWebhookSignatureException.class,
                () -> validator.validate("{}", "sha256=deadbeef"));
    }

    @Test
    void validateAllowsInvalidSignatureInDevelopment() {
        Environment environment = createMockEnvironment(true);
        MetaWebhookSignatureValidator validator = new MetaWebhookSignatureValidator(APP_SECRET, environment);

        assertDoesNotThrow(() -> validator.validate("{}", "sha256=deadbeef"));
    }

    @Test
    void validateSkipsWhenSecretNotConfigured() {
        Environment environment = createMockEnvironment(false);
        MetaWebhookSignatureValidator validator = new MetaWebhookSignatureValidator("", environment);

        assertDoesNotThrow(() -> validator.validate("{}", null));
    }

    private Environment createMockEnvironment(boolean isDevelopment) {
        Environment environment = mock(Environment.class);
        String[] profiles = isDevelopment ? new String[]{"dev"} : new String[]{"prod"};
        when(environment.getActiveProfiles()).thenReturn(profiles);
        return environment;
    }

    private String hmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte value : hash) {
                hex.append(String.format("%02x", value));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
