package com.hookflow.app.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MetaSignedRequestPayload(
        @JsonProperty("user_id") String userId,
        String algorithm,
        @JsonProperty("issued_at") Long issuedAt,
        Long expires
) {
}
