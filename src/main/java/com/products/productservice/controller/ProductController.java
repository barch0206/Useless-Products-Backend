package com.products.productservice.controller;

import com.products.productservice.model.Product;
import com.products.productservice.model.ProductResponseDto;
import com.products.productservice.model.RandomProductsResponseDto;
import com.products.productservice.service.RandomProductService;
import com.products.productservice.service.SearchProductService;
import com.products.productservice.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException; // Import this

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "${app.allowed.origins}")
public class ProductController {

    private final RandomProductService randomProductService;
    private final SearchProductService searchProductService;
    private final RateLimitService rateLimitService;

    public ProductController(RandomProductService randomProductService, 
                             SearchProductService searchProductService,
                             RateLimitService rateLimitService) {
        this.randomProductService = randomProductService;
        this.searchProductService = searchProductService;
        this.rateLimitService = rateLimitService;
    }

    @GetMapping("/products/random")
    public ResponseEntity<RandomProductsResponseDto> getRandomProducts(
            @RequestParam(name = "total") int total,
            @RequestParam(name = "excludeId", required = false) Integer excludeId,
            HttpServletRequest request) {
        
        checkRateLimit(request);

        List<Product> products = randomProductService.getRandomProducts(total, excludeId);
        return mapToResponse(products);
    }

    @GetMapping("/products/search")
    public ResponseEntity<RandomProductsResponseDto> searchProducts(
            @RequestParam(name = "q") String query,
            @RequestParam(name = "limit", defaultValue = "10") int limit,
            HttpServletRequest request) {
        
        checkRateLimit(request);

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
        if (product == null) return ResponseEntity.notFound().build();

        return ResponseEntity.ok(new ProductResponseDto(
            product.getId(), 
            product.getProductName(), 
            product.getDescription(), 
            product.getImagePath()
        ));
    }

    /**
     * Internal Rate Limit Checker
     * Throws ResponseStatusException which is caught by GlobalExceptionHandler
     */
    private void checkRateLimit(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        if (!rateLimitService.resolveBucket(ip).tryConsume(1)) {
            throw new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS, 
                "Take a breath! You're searching too fast for our stupid servers."
            );
        }
    }

    // Helper Method - TODO: Rename randomproductsresponsedto later
    private ResponseEntity<RandomProductsResponseDto> mapToResponse(List<Product> products) {
        List<ProductResponseDto> items = products.stream()
                .map(p -> new ProductResponseDto(p.getId(), p.getProductName(), p.getDescription(), p.getImagePath()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(new RandomProductsResponseDto(items.size(), items));
    }
}