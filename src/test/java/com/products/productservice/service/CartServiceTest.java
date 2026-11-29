package com.products.productservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.products.productservice.model.Cart;
import com.products.productservice.model.CartItem;
import com.products.productservice.model.CartItemId;
import com.products.productservice.model.CheckoutResponse;
import com.products.productservice.model.Product;
import com.products.productservice.repository.CartItemRepository;
import com.products.productservice.repository.CartRepository;
import com.products.productservice.repository.ProductRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private ProductRepository productRepository;

    private CartService cartService;
    private UUID userId;
    private UUID cartId;
    private Cart cart;

    @BeforeEach
    void setUp() {
        cartService = new CartService(cartRepository, cartItemRepository, productRepository);
        userId = UUID.randomUUID();
        cart = new Cart(userId);
        cartId = cart.getId();
    }

    @Test
    void checkoutFulfillsAvailableQuantityAndRetainsShortage() {
        Product product = product(42L, 3, true);
        CartItem item = new CartItem(new CartItemId(cartId, "product-42"), 4);
        when(cartRepository.findByUserIdForUpdate(userId)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByIdCartIdOrderByIdProductIdAsc(cartId)).thenReturn(List.of(item));
        when(productRepository.findAllByIdInOrderByIdForUpdate(List.of(42L))).thenReturn(List.of(product));
        when(productRepository.saveAll(any())).thenAnswer(invocation -> {
            Iterable<Product> products = invocation.getArgument(0);
            List<Product> saved = new ArrayList<>();
            products.forEach(saved::add);
            return saved;
        });

        CheckoutResponse response = cartService.checkout(userId);

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).requestedQuantity()).isEqualTo(4);
        assertThat(response.items().get(0).fulfilledQuantity()).isEqualTo(3);
        assertThat(response.items().get(0).unfulfilledQuantity()).isEqualTo(1);
        assertThat(response.items().get(0).refundAmountCents()).isEqualTo(1999);
        assertThat(response.totalRefundAmountCents()).isEqualTo(1999);
        assertThat(product.getStockQuantity()).isZero();
        verify(cartItemRepository).upsert(cartId, "product-42", 1);
        verify(cartItemRepository, never()).deleteByIdCartIdAndIdProductId(cartId, "product-42");
    }

    @Test
    void checkoutReportsUnavailableStockWithoutChangingIt() {
        Product product = product(43L, 0, true);
        CartItem item = new CartItem(new CartItemId(cartId, "product-43"), 2);
        when(cartRepository.findByUserIdForUpdate(userId)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByIdCartIdOrderByIdProductIdAsc(cartId)).thenReturn(List.of(item));
        when(productRepository.findAllByIdInOrderByIdForUpdate(List.of(43L))).thenReturn(List.of(product));
        when(productRepository.saveAll(any())).thenAnswer(invocation -> {
            Iterable<Product> products = invocation.getArgument(0);
            List<Product> saved = new ArrayList<>();
            products.forEach(saved::add);
            return saved;
        });

        CheckoutResponse response = cartService.checkout(userId);

        assertThat(response.items().get(0).fulfilledQuantity()).isZero();
        assertThat(response.items().get(0).unfulfilledQuantity()).isEqualTo(2);
        assertThat(response.items().get(0).refundAmountCents()).isEqualTo(3998);
        assertThat(product.getStockQuantity()).isZero();
        verify(cartItemRepository).upsert(cartId, "product-43", 2);
        verify(cartItemRepository, never()).deleteByIdCartIdAndIdProductId(cartId, "product-43");
    }

    @Test
    void checkoutFulfillsNonProductItemsWithoutLookingUpStock() {
        String itemId = "service-abc123";
        CartItem item = new CartItem(new CartItemId(cartId, itemId), 2);
        when(cartRepository.findByUserIdForUpdate(userId)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByIdCartIdOrderByIdProductIdAsc(cartId)).thenReturn(List.of(item));

        CheckoutResponse response = cartService.checkout(userId);

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).productId()).isEqualTo(itemId);
        assertThat(response.items().get(0).fulfilledQuantity()).isEqualTo(2);
        assertThat(response.items().get(0).unfulfilledQuantity()).isZero();
        assertThat(response.totalRefundAmountCents()).isZero();
        verify(cartItemRepository).deleteByIdCartIdAndIdProductId(cartId, itemId);
        verify(productRepository, never()).findAllByIdInOrderByIdForUpdate(any());
        verify(productRepository, never()).saveAll(any());
    }

    @Test
    void setNonProductItemPreservesItsFullIdAndSkipsProductLookup() {
        String itemId = "service-abc123";
        when(cartRepository.findByUserIdForUpdate(userId)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByIdCartIdOrderByIdProductIdAsc(cartId)).thenReturn(List.of());

        cartService.setItemQuantity(userId, itemId, 3);

        verify(cartItemRepository).upsert(cartId, itemId, 3);
        verify(productRepository, never()).findByIdAndIsActiveTrue(any());
    }

    @Test
    void setProductItemPreservesFullIdWhileUsingNumericSuffixForLookup() {
        Product product = product(42L, 3, true);
        when(cartRepository.findByUserIdForUpdate(userId)).thenReturn(Optional.of(cart));
        when(productRepository.findByIdAndIsActiveTrue(42L)).thenReturn(Optional.of(product));
        when(cartItemRepository.findByIdCartIdOrderByIdProductIdAsc(cartId)).thenReturn(List.of());

        cartService.setItemQuantity(userId, "product-042", 3);

        verify(cartItemRepository).upsert(cartId, "product-042", 3);
        verify(productRepository).findByIdAndIsActiveTrue(42L);
    }

    private Product product(Long id, int stock, boolean active) {
        Instant timestamp = Instant.parse("2026-01-02T03:04:05Z");
        return new Product(
                id,
                "product-" + id,
                "Product " + id,
                "Tagline",
                "Description",
                "Category",
                1999,
                null,
                "Minor Annoyance",
                stock,
                active,
                false,
                timestamp,
                timestamp);
    }

}
