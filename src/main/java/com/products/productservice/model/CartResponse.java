package com.products.productservice.model;

import java.util.List;
import java.util.UUID;

public record CartResponse(UUID id, List<CartItemResponse> items, long totalPriceCents, long smallCartFee) {
}
