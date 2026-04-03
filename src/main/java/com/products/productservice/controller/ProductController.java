package com.products.productservice.controller;

import com.products.productservice.model.Product;
import com.products.productservice.model.ProductResponseDto;
import com.products.productservice.model.RandomProductsResponseDto;
import com.products.productservice.service.RandomProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class ProductController {

    private final RandomProductService randomProductService;

    public ProductController(RandomProductService randomProductService) {
        this.randomProductService = randomProductService;
    }

    @GetMapping("/products/random")
    public ResponseEntity<RandomProductsResponseDto> getRandomProducts(
            @RequestParam(name = "total") int total,
            @RequestParam(name = "excludeId", required = false) Integer excludeId) {
        if (total <= 0) {
            return ResponseEntity.badRequest().build();
        }

        List<Product> products = randomProductService.getRandomProducts(total, excludeId);

        List<ProductResponseDto> items = products.stream()
                .map(p -> new ProductResponseDto(p.getId(), p.getProductName(), p.getDescription(), p.getImagePath()))
                .collect(Collectors.toList());

        RandomProductsResponseDto response = new RandomProductsResponseDto(items.size(), items);
        return ResponseEntity.ok(response);
    }
}
