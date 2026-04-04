package com.products.productservice.service;

import com.products.productservice.model.Product;
import com.products.productservice.repository.ProductRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class SearchProductService {

    private final ProductRepository productRepository;

    public SearchProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<Product> searchProducts(String query, int limit) {
        // Defensive checks: if query is empty or limit is non-positive, return empty list
        if (query == null || query.trim().isEmpty() || limit <= 0) {
            return new ArrayList<>();
        }
        
        // We use Pageable to enforce the 'limit' at the database level
        Pageable limitSettings = PageRequest.of(0, limit);
        return productRepository.searchProducts(query.trim(), limitSettings);
    }
}