package com.products.productservice.service;

import com.products.productservice.model.Product;
import com.products.productservice.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

@Service
public class RandomProductService {

    private final ProductRepository productRepository;
    private final Random random;

    public RandomProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
        this.random = new Random();
    }

    public List<Product> getRandomProducts(int total, Integer excludeId) {
        // Defensive check: total must be positive
        if (total <= 0)
            return new ArrayList<>();

        // Defensive check: If excludeId is null, we pass a value that won't exist (like
        // -1)
        // TODO: Handle it with a separate repository method.
        int idToExclude = (excludeId != null) ? excludeId : -1;

        return productRepository.findRandomProducts(total, idToExclude);
    }

    public Product getSingleRandomProduct() {
        List<Product> products = productRepository.findRandomProducts(1, -1);
        return products.isEmpty() ? null : products.get(0);
    }
}
