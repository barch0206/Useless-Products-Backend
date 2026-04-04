package com.products.productservice.controller;

import com.products.productservice.model.Product;
import com.products.productservice.model.ProductResponseDto;
// TODO: Rename this DTO to 'ProductListResponseDto' later
import com.products.productservice.model.RandomProductsResponseDto;
import com.products.productservice.service.RandomProductService;
import com.products.productservice.service.SearchProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "*")
public class ProductController {

    private final RandomProductService randomProductService;
    private final SearchProductService searchProductService;

    public ProductController(RandomProductService randomProductService, SearchProductService searchProductService) {
        this.randomProductService = randomProductService;
        this.searchProductService = searchProductService;
    }

    @GetMapping("/products/random")
    public ResponseEntity<RandomProductsResponseDto> getRandomProducts(
            @RequestParam(name = "total") int total,
            @RequestParam(name = "excludeId", required = false) Integer excludeId) {
        
        List<Product> products = randomProductService.getRandomProducts(total, excludeId);
        return mapToResponse(products);
    }

    @GetMapping("/products/search")
    public ResponseEntity<RandomProductsResponseDto> searchProducts(
            @RequestParam(name = "q") String query,
            @RequestParam(name = "limit", defaultValue = "10") int limit) {
        
        List<Product> products = searchProductService.searchProducts(query, limit);
        return mapToResponse(products);
    }

    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("OK - Service is running");
    }

    @GetMapping("/products/exhibit")
    public ResponseEntity<ProductResponseDto> exhibitProduct() {
        Product product = randomProductService.getSingleRandomProduct();
        
        if (product == null) {
            return ResponseEntity.notFound().build();
        }

        ProductResponseDto response = new ProductResponseDto(
            product.getId(), 
            product.getProductName(), 
            product.getDescription(), 
            product.getImagePath()
        );

        return ResponseEntity.ok(response);
    }

    // Helper method - TODO: Rename it to 'mapToProductListResponse' later
    private ResponseEntity<RandomProductsResponseDto> mapToResponse(List<Product> products) {
        List<ProductResponseDto> items = products.stream()
                .map(p -> new ProductResponseDto(p.getId(), p.getProductName(), p.getDescription(), p.getImagePath()))
                .collect(Collectors.toList());

        return ResponseEntity.ok(new RandomProductsResponseDto(items.size(), items));
    }
}