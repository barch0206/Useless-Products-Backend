package com.products.productservice.service;

import com.products.productservice.model.Product;
import com.products.productservice.repository.ProductRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class RandomProductService {

    private final ProductRepository productRepository;

    public RandomProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<Product> getRandomProducts(int total, Long excludeId) {
        // Defensive check: total must be positive
        if (total <= 0)
            return new ArrayList<>();

        // Defensive check: If excludeId is null, we pass a value that won't exist (like
        // -1)
        // TODO: Handle it with a separate repository method.
        long idToExclude = (excludeId != null) ? excludeId : -1L;

        return productRepository.findRandomProducts(total, idToExclude);
    }

    public Product getSingleRandomProduct() {
        List<Product> products = productRepository.findRandomProducts(1, -1L);
        return products.isEmpty() ? null : products.get(0);
    }
}
