package com.products.productservice.service;

import com.products.productservice.model.Cart;
import com.products.productservice.model.CartItem;
import com.products.productservice.model.CartItemId;
import com.products.productservice.model.CartItemResponse;
import com.products.productservice.model.CartResponse;
import com.products.productservice.model.CheckoutItemResponse;
import com.products.productservice.model.CheckoutResponse;
import com.products.productservice.model.Product;
import com.products.productservice.repository.CartItemRepository;
import com.products.productservice.repository.CartRepository;
import com.products.productservice.repository.ProductRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductRepository productRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public CartResponse getCart(UUID userId) {
        Cart cart = getOrCreateCart(userId, false);
        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponse setItemQuantity(UUID userId, Long productId, int quantity) {
        Cart cart = getOrCreateCart(userId, true);
        Product product = productRepository.findByIdAndIsActiveTrue(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Active product not found."));
        cartItemRepository.upsert(cart.getId(), product.getId(), quantity);
        cart.touch();
        return buildCartResponse(cart);
    }

    @Transactional
    public void removeItem(UUID userId, Long productId) {
        Cart cart = getOrCreateCart(userId, true);
        cartItemRepository.deleteByIdCartIdAndIdProductId(cart.getId(), productId);
        cart.touch();
    }

    @Transactional
    public void clearCart(UUID userId) {
        Cart cart = getOrCreateCart(userId, true);
        cartItemRepository.deleteByIdCartId(cart.getId());
        cart.touch();
    }

    @Transactional
    public CheckoutResponse checkout(UUID userId) {
        Cart cart = getOrCreateCart(userId, true);
        List<CartItem> cartItems = cartItemRepository.findByIdCartIdOrderByIdProductIdAsc(cart.getId());
        if (cartItems.isEmpty()) {
            return new CheckoutResponse(List.of(), 0);
        }

        List<Long> productIds = cartItems.stream()
                .map(item -> item.getId().getProductId())
                .toList();
        Map<Long, Product> products = productRepository.findAllByIdInOrderByIdForUpdate(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<CheckoutItemResponse> results = new ArrayList<>();
        long totalRefundAmountCents = 0;
        for (CartItem item : cartItems) {
            Long productId = item.getId().getProductId();
            Product product = products.get(productId);
            if (product == null) {
                throw new IllegalStateException("A cart item references a product that does not exist.");
            }

            int requestedQuantity = item.getQuantity();
            int availableQuantity = product.isActive() ? product.getStockQuantity() : 0;
            int fulfilledQuantity = Math.min(requestedQuantity, availableQuantity);
            int unfulfilledQuantity = requestedQuantity - fulfilledQuantity;
            long refundAmountCents = Math.multiplyExact((long) product.getBasePriceCents(), unfulfilledQuantity);
            totalRefundAmountCents = Math.addExact(totalRefundAmountCents, refundAmountCents);

            product.decreaseStockQuantity(fulfilledQuantity);
            if (unfulfilledQuantity == 0) {
                cartItemRepository.deleteByIdCartIdAndIdProductId(cart.getId(), productId);
            } else {
                cartItemRepository.upsert(cart.getId(), productId, unfulfilledQuantity);
            }

            results.add(new CheckoutItemResponse(
                    productId,
                    product.getName(),
                    requestedQuantity,
                    fulfilledQuantity,
                    unfulfilledQuantity,
                    product.getBasePriceCents(),
                    refundAmountCents));
        }
        productRepository.saveAll(products.values());
        cart.touch();
        return new CheckoutResponse(results, totalRefundAmountCents);
    }

    private Cart getOrCreateCart(UUID userId, boolean lock) {
        if (!lock) {
            return cartRepository.findByUserId(userId).orElseGet(() -> {
                cartRepository.createIfMissing(userId);
                return cartRepository.findByUserId(userId)
                        .orElseThrow(() -> new IllegalStateException("Failed to create the user's cart."));
            });
        }
        cartRepository.createIfMissing(userId);
        return cartRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new IllegalStateException("Failed to create or load the user's cart."));
    }

    private CartResponse buildCartResponse(Cart cart) {
        List<CartItem> items = cartItemRepository.findByIdCartIdOrderByIdProductIdAsc(cart.getId());
        if (items.isEmpty()) {
            return new CartResponse(cart.getId(), List.of(), 0);
        }

        Map<Long, Product> products = productRepository.findAllById(
                        items.stream().map(item -> item.getId().getProductId()).toList())
                .stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        List<CartItemResponse> responseItems = new ArrayList<>();
        long totalPriceCents = 0;
        for (CartItem item : items) {
            Product product = products.get(item.getId().getProductId());
            if (product == null) {
                throw new IllegalStateException("A cart item references a product that does not exist.");
            }
            CartItemResponse responseItem = CartItemResponse.from(item, product);
            responseItems.add(responseItem);
            totalPriceCents = Math.addExact(totalPriceCents, responseItem.lineTotalCents());
        }
        return new CartResponse(cart.getId(), responseItems, totalPriceCents);
    }
}
