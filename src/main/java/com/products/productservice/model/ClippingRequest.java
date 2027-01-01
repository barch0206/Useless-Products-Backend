package com.products.productservice.model;

import jakarta.validation.constraints.NotBlank;

public record ClippingRequest(
        @NotBlank String type,
        @NotBlank String content) {
}
