package com.products.productservice.model;

public record CartItemResponse(
    String productId,
        String slug,
        String name,
        int quantity,
        int unitPriceCents,
        long lineTotalCents,
    Integer stockQuantity,
    Boolean isActive) {

    public static CartItemResponse from(CartItem cartItem, Product product) {
        return new CartItemResponse(
            cartItem.getId().getProductId(),
                product.getSlug(),
                product.getName(),
                cartItem.getQuantity(),
                product.getBasePriceCents(),
                (long) product.getBasePriceCents() * cartItem.getQuantity(),
                product.getStockQuantity(),
                product.isActive());
    }

    public static CartItemResponse forNonProduct(CartItem cartItem) {
        return new CartItemResponse(
                cartItem.getId().getProductId(), null, null, cartItem.getQuantity(), 0, 0, null, true);
    }
}
