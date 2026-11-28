package com.products.productservice.model;

import java.time.Instant;

public record ProductResponseDto(
        Long id,
        String slug,
        String name,
        String shortTagline,
        String description,
        String category,
        int basePriceCents,
        String codeSnippet,
        String severityDefault,
        int stockQuantity,
        boolean isActive,
        boolean isFeatured,
        Instant createdAt,
        Instant updatedAt) {

    public static ProductResponseDto from(Product product) {
        return new ProductResponseDto(
                product.getId(),
                product.getSlug(),
                product.getName(),
                product.getShortTagline(),
                product.getDescription(),
                product.getCategory(),
                product.getBasePriceCents(),
                product.getCodeSnippet(),
                product.getSeverityDefault(),
                product.getStockQuantity(),
                product.isActive(),
                product.isFeatured(),
                product.getCreatedAt(),
                product.getUpdatedAt());
    }
}
