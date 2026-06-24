package com.hookflow.app.util;

import tools.jackson.databind.ObjectMapper;
import com.hookflow.app.dto.MetaSignedRequestPayload;
import com.hookflow.app.exception.InvalidMetaSignedRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class MetaSignedRequestDecoderTest {

    private static final String APP_SECRET = "test-app-secret";

    private MetaSignedRequestDecoder decoder;

    @BeforeEach
    void setUp() {
        decoder = new MetaSignedRequestDecoder(new ObjectMapper());
    }

    @Test
    void decodeValidSignedRequest() {
        String signedRequest = buildSignedRequest("{\"user_id\":\"218471\",\"algorithm\":\"HMAC-SHA256\"}");

        MetaSignedRequestPayload payload = decoder.decode(signedRequest, APP_SECRET);

        assertEquals("218471", payload.userId());
    }

    @Test
    void decodeRejectsInvalidSignature() {
        String signedRequest = "invalid-signature." + encodePayload("{\"user_id\":\"218471\"}");

        assertThrows(InvalidMetaSignedRequestException.class,
                () -> decoder.decode(signedRequest, APP_SECRET));
    }

    @Test
    void decodeRejectsExpiredRequest() {
        long expired = (System.currentTimeMillis() / 1000) - 3600;
        String signedRequest = buildSignedRequest(
                "{\"user_id\":\"218471\",\"algorithm\":\"HMAC-SHA256\",\"expires\":" + expired + "}");

        assertThrows(InvalidMetaSignedRequestException.class,
                () -> decoder.decode(signedRequest, APP_SECRET));
    }

    private String buildSignedRequest(String jsonPayload) {
        String encodedPayload = encodePayload(jsonPayload);
        String encodedSignature = sign(encodedPayload);
        return encodedSignature + "." + encodedPayload;
    }

    private String encodePayload(String jsonPayload) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(jsonPayload.getBytes(StandardCharsets.UTF_8));
    }

    private String sign(String encodedPayload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(APP_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] signature = mac.doFinal(encodedPayload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
