package com.products.productservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class CartItemId implements Serializable {

    @Column(name = "cart_id")
    private UUID cartId;

    @Column(name = "product_id")
    private String productId;

    protected CartItemId() {
    }

    public CartItemId(UUID cartId, String productId) {
        this.cartId = cartId;
        this.productId = productId;
    }

    public UUID getCartId() {
        return cartId;
    }

    public String getProductId() {
        return productId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CartItemId that)) {
            return false;
        }
        return Objects.equals(cartId, that.cartId) && Objects.equals(productId, that.productId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cartId, productId);
    }
}
