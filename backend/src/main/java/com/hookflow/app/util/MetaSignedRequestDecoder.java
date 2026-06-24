package com.hookflow.app.util;

import tools.jackson.databind.ObjectMapper;
import com.hookflow.app.dto.MetaSignedRequestPayload;
import com.hookflow.app.exception.InvalidMetaSignedRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

@Component
@Slf4j
public class MetaSignedRequestDecoder {

    private static final String HMAC_SHA256 = "HmacSHA256";

    private final ObjectMapper objectMapper;

    public MetaSignedRequestDecoder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public MetaSignedRequestPayload decode(String signedRequest, String appSecret) {
        if (signedRequest == null || signedRequest.isBlank()) {
            throw new InvalidMetaSignedRequestException("signed_request is required");
        }
        if (appSecret == null || appSecret.isBlank()) {
            throw new InvalidMetaSignedRequestException("meta.app.secret is not configured");
        }

        String[] parts = signedRequest.split("\\.", 2);
        if (parts.length != 2) {
            throw new InvalidMetaSignedRequestException("Invalid signed_request format");
        }

        String encodedSignature = parts[0];
        String encodedPayload = parts[1];

        byte[] expectedSignature = hmacSha256(encodedPayload, appSecret);
        byte[] actualSignature;
        try {
            actualSignature = base64UrlDecode(encodedSignature);
        } catch (IllegalArgumentException ex) {
            throw new InvalidMetaSignedRequestException("Invalid signed_request signature encoding");
        }

        if (!MessageDigest.isEqual(expectedSignature, actualSignature)) {
            throw new InvalidMetaSignedRequestException("signed_request signature verification failed");
        }

        try {
            String json = new String(base64UrlDecode(encodedPayload), StandardCharsets.UTF_8);
            MetaSignedRequestPayload payload = objectMapper.readValue(json, MetaSignedRequestPayload.class);

            if (payload.userId() == null || payload.userId().isBlank()) {
                throw new InvalidMetaSignedRequestException("signed_request payload missing user_id");
            }

            if (payload.expires() != null && payload.expires() < (System.currentTimeMillis() / 1000)) {
                throw new InvalidMetaSignedRequestException("signed_request has expired");
            }

            return payload;
        } catch (InvalidMetaSignedRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to parse signed_request payload", ex);
            throw new InvalidMetaSignedRequestException("Unable to parse signed_request payload");
        }
    }

    private byte[] hmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new InvalidMetaSignedRequestException("Unable to verify signed_request signature");
        }
    }

    private byte[] base64UrlDecode(String value) {
        return Base64.getUrlDecoder().decode(value);
    }
}
