package com.hookflow.app.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record InstagramWebhookDto(
        String object,
        List<Entry> entry
) {
    public record Entry(
            String id,
            long time,
            List<Change> changes
    ) {}

    public record Change(
            String field,
            Value value
    ) {}

    public record Value(
            String id, // ID del comentario
            String text, // Texto del comentario
            Media media,
            From from
    ) {}

    public record Media(
            String id, // ID del Post/Reel
            @JsonProperty("media_product_type") String mediaProductType
    ) {}

    public record From(
            String id, // ID del usuario de Instagram que comenta
            String username
    ) {}
}