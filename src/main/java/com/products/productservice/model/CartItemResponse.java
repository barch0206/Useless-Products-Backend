package com.products.productservice.model;

public record CartItemResponse(
        Long productId,
        String slug,
        String name,
        int quantity,
        int unitPriceCents,
        long lineTotalCents,
        int stockQuantity,
        boolean isActive) {

    public static CartItemResponse from(CartItem cartItem, Product product) {
        return new CartItemResponse(
                product.getId(),
                product.getSlug(),
                product.getName(),
                cartItem.getQuantity(),
                product.getBasePriceCents(),
                (long) product.getBasePriceCents() * cartItem.getQuantity(),
                product.getStockQuantity(),
                product.isActive());
    }
}
