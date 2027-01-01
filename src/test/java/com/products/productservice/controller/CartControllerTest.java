package com.products.productservice.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.products.productservice.model.CartItemRequest;
import com.products.productservice.model.CartResponse;
import com.products.productservice.service.CartService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;

@ExtendWith(MockitoExtension.class)
class CartControllerTest {

    @Mock
    private CartService cartService;

    private CartController cartController;

    @BeforeEach
    void setUp() {
        cartController = new CartController(cartService);
    }

    @Test
    void cartIsScopedToAuthenticatedJwtSubject() {
        UUID userId = UUID.randomUUID();
        CartResponse response = new CartResponse(UUID.randomUUID(), List.of(), 0, 0);
        when(cartService.getCart(userId)).thenReturn(response);

        org.assertj.core.api.Assertions.assertThat(cartController.getCart(jwt(userId))).isEqualTo(response);

        verify(cartService).getCart(userId);
    }

    @Test
    void quantityUpdateUsesAuthenticatedUserAndRequestedProduct() {
        UUID userId = UUID.randomUUID();
        UUID cartId = UUID.randomUUID();
        when(cartService.setItemQuantity(userId, "product-42", 3)).thenReturn(new CartResponse(cartId, List.of(), 0, 0));

        cartController.setItemQuantity(jwt(userId), "product-42", new CartItemRequest(3));

        verify(cartService).setItemQuantity(userId, "product-42", 3);
    }

    private Jwt jwt(UUID userId) {
        Instant now = Instant.now();
        return Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .subject(userId.toString())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(60))
                .build();
    }
}
