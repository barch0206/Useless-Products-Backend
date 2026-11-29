package com.products.productservice.repository;

import com.products.productservice.model.CartItem;
import com.products.productservice.model.CartItemId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CartItemRepository extends JpaRepository<CartItem, CartItemId> {

    List<CartItem> findByIdCartIdOrderByIdProductIdAsc(UUID cartId);

    @Modifying
    @Query(value = """
            INSERT INTO public.cart_items (cart_id, product_id, quantity, created_at, updated_at)
            VALUES (:cartId, :productId, :quantity, now(), now())
            ON CONFLICT (cart_id, product_id)
            DO UPDATE SET quantity = EXCLUDED.quantity, updated_at = now()
            """, nativeQuery = true)
    void upsert(
            @Param("cartId") UUID cartId,
            @Param("productId") String productId,
            @Param("quantity") int quantity);

    void deleteByIdCartIdAndIdProductId(UUID cartId, String productId);

    void deleteByIdCartId(UUID cartId);
}
