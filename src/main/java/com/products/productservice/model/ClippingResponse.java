package com.products.productservice.model;

import java.time.Instant;

public record ClippingResponse(Long id, Instant createdAt, String type, String content) {

    public static ClippingResponse from(Clipping clipping) {
        return new ClippingResponse(
                clipping.getId(),
                clipping.getCreatedAt(),
                clipping.getType(),
                clipping.getContent());
    }
}
