package com.products.productservice.model;

public record CheckoutItemResponse(
        Long productId,
        String name,
        int requestedQuantity,
        int fulfilledQuantity,
        int unfulfilledQuantity,
        int unitPriceCents,
        long refundAmountCents) {
}
