package com.products.productservice.service;

import com.products.productservice.model.Product;
import com.products.productservice.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProductPaginationService {

    private final ProductRepository productRepository;

    public ProductPaginationService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Fetches products using true SQL offset and limit.
     */
    public List<Product> getPaginatedProducts(int offset, int limit) {
        return productRepository.findAllWithOffset(limit, offset);
    }
}