package com.products.productservice.model;

import java.util.List;

public record CheckoutResponse(List<CheckoutItemResponse> items, long totalRefundAmountCents) {
}
