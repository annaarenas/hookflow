package com.hookflow.app.util;

import com.hookflow.app.exception.InvalidWebhookSignatureException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

@Component
@Slf4j
public class MetaWebhookSignatureValidator {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final String SHA256_PREFIX = "sha256=";

    private final String appSecret;
    private final boolean validationEnabled;
    private final boolean isDevelopment;
    private final Environment environment;

    public MetaWebhookSignatureValidator(
            @Value("${meta.app.secret:}") String appSecret,
            Environment environment) {
        this.appSecret = appSecret;
        this.environment = environment;
        this.validationEnabled = appSecret != null && !appSecret.isBlank();
        this.isDevelopment = isDevEnvironment();
    }

    private boolean isDevEnvironment() {
        String[] activeProfiles = environment.getActiveProfiles();
        return activeProfiles.length == 0 || Arrays.asList(activeProfiles).contains("dev");
    }

    public void validate(String rawBody, String signatureHeader) {
        if (!validationEnabled) {
            log.debug("Webhook signature validation skipped: meta.app.secret not configured");
            return;
        }

        if (signatureHeader == null || !signatureHeader.startsWith(SHA256_PREFIX)) {
            if (isDevelopment) {
                log.warn("Webhook signature validation failed in development mode: Missing or invalid X-Hub-Signature-256 header. Allowing request to proceed.");
                return;
            }
            throw new InvalidWebhookSignatureException("Missing or invalid X-Hub-Signature-256 header");
        }

        String expectedSignature = SHA256_PREFIX + hmacSha256Hex(rawBody);
        if (!MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.UTF_8),
                signatureHeader.getBytes(StandardCharsets.UTF_8))) {
            if (isDevelopment) {
                log.warn("Webhook signature mismatch in development mode. Expected: {}, Received: {}. Allowing request to proceed.",
                        expectedSignature, signatureHeader);
                return;
            }
            throw new InvalidWebhookSignatureException("Webhook signature mismatch");
        }
    }

    private String hmacSha256Hex(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(appSecret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hash);
        } catch (Exception ex) {
            if (isDevelopment) {
                log.warn("Unable to validate webhook signature in development mode: {}", ex.getMessage());
                return "";
            }
            throw new InvalidWebhookSignatureException("Unable to validate webhook signature");
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder hex = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            hex.append(String.format("%02x", value));
        }
        return hex.toString();
    }
}
