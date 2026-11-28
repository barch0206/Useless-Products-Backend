package com.products.productservice.service;

import com.products.productservice.model.Product;
import com.products.productservice.repository.ProductRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class ProductPaginationService {

    private final ProductRepository productRepository;

    public ProductPaginationService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Fetches products using true SQL offset and limit.
     */
    public List<Product> getPaginatedProducts(int offset, int limit, String category, Boolean featured) {
        return productRepository.findAllWithOffset(limit, offset, category, featured);
    }

    public Optional<Product> getActiveProductBySlug(String slug) {
        return productRepository.findBySlugAndIsActiveTrue(slug);
    }
}