package com.products.productservice.controller;

import com.products.productservice.model.Product;
import com.products.productservice.model.ProductResponseDto;
import com.products.productservice.model.RandomProductsResponseDto;
import com.products.productservice.service.RandomProductService;
import com.products.productservice.service.SearchProductService;
import com.products.productservice.service.ProductPaginationService;
import com.products.productservice.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "${app.allowed.origins}")
public class ProductController {

    private final RandomProductService randomProductService;
    private final SearchProductService searchProductService;
    private final RateLimitService rateLimitService;
    private final ProductPaginationService productPaginationService;

    public ProductController(RandomProductService randomProductService,
            SearchProductService searchProductService,
            RateLimitService rateLimitService,
            ProductPaginationService productPaginationService) {
        this.randomProductService = randomProductService;
        this.searchProductService = searchProductService;
        this.rateLimitService = rateLimitService;
        this.productPaginationService = productPaginationService;
    }

    @GetMapping("/products")
    public ResponseEntity<RandomProductsResponseDto> getAllProducts(
            @RequestParam(name = "offset", defaultValue = "0") int offset,
            @RequestParam(name = "limit", defaultValue = "10") int limit,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "featured", required = false) Boolean featured,
            HttpServletRequest request) {

        checkRateLimit(request);

        if (limit > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Limit is too high. Maximum allowed is 20.");
        }
        if (limit <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Limit must be greater than 0.");
        }
        if (offset < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Offset cannot be negative.");
        }
        if (category != null && category.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category cannot be empty.");
        }

        List<Product> products = productPaginationService.getPaginatedProducts(
                offset, limit, category == null ? null : category.trim(), featured);
        return mapToResponse(products);
    }

    @GetMapping("/products/random")
    public ResponseEntity<RandomProductsResponseDto> getRandomProducts(
            @RequestParam(name = "total", defaultValue = "10") int total,
            @RequestParam(name = "excludeId", required = false) Long excludeId,
            HttpServletRequest request) {

        checkRateLimit(request);

        // Validation for Random Products
        if (total > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot request more than 50 random products.");
        }
        if (total <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Total must be at least 1.");
        }

        List<Product> products = randomProductService.getRandomProducts(total, excludeId);
        return mapToResponse(products);
    }

    @GetMapping("/products/search")
    public ResponseEntity<RandomProductsResponseDto> searchProducts(
            @RequestParam(name = "q") String query,
            @RequestParam(name = "limit", defaultValue = "10") int limit,
            HttpServletRequest request) {

        checkRateLimit(request);

        // Validation for Search Query
        if (query == null || query.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search query 'q' cannot be empty.");
        }
        // Validation for Search Limit
        if (limit > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search limit cannot exceed 20.");
        }
        if (limit <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Limit must be greater than 0.");
        }

        List<Product> products = searchProductService.searchProducts(query, limit);
        return mapToResponse(products);
    }

    @GetMapping("/products/{slug}")
    public ResponseEntity<ProductResponseDto> getProductBySlug(@PathVariable String slug) {
        Product product = productPaginationService.getActiveProductBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));
        return ResponseEntity.ok(ProductResponseDto.from(product));
    }

    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("OK - Service is running");
    }

    @GetMapping("/products/exhibit")
    public ResponseEntity<ProductResponseDto> exhibitProduct() {
        Product product = randomProductService.getSingleRandomProduct();
        if (product == null)
            return ResponseEntity.notFound().build();

        return ResponseEntity.ok(ProductResponseDto.from(product));
    }

    private void checkRateLimit(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        if (!rateLimitService.resolveBucket(ip).tryConsume(1)) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Take a breath! You're searching too fast for our stupid servers.");
        }
    }

    private ResponseEntity<RandomProductsResponseDto> mapToResponse(List<Product> products) {
        List<ProductResponseDto> items = products.stream()
                .map(ProductResponseDto::from)
                .collect(Collectors.toList());
        return ResponseEntity.ok(new RandomProductsResponseDto(items.size(), items));
    }
}