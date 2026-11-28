package com.products.productservice;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.products.productservice.controller.ProductController;
import com.products.productservice.model.Product;
import com.products.productservice.service.ProductPaginationService;
import com.products.productservice.service.RandomProductService;
import com.products.productservice.service.RateLimitService;
import com.products.productservice.service.SearchProductService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock
    private RandomProductService randomProductService;

    @Mock
    private SearchProductService searchProductService;

    @Mock
    private ProductPaginationService productPaginationService;

    private MockMvc mockMvc;
    private Product product;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ProductController(
                randomProductService,
                searchProductService,
                new RateLimitService(),
                productPaginationService))
                .addPlaceholderValue("app.allowed.origins", "http://localhost:3000")
                .build();
        Instant timestamp = Instant.parse("2026-01-02T03:04:05Z");
        product = new Product(
                42L,
                "delete-from-without-where",
                "The DELETE FROM Without a WHERE Clause",
                "One query. Every row. Gone.",
                "A satirical pitch with a real engineering note.",
                "Database",
                1999,
                "DELETE FROM products;",
                "SEV-1 Outage",
                3,
                true,
                true,
                timestamp,
                timestamp);
    }

    @Test
    void getAllProductsReturnsCatalogFieldsInExistingEnvelope() throws Exception {
        when(productPaginationService.getPaginatedProducts(0, 10, null, null)).thenReturn(List.of(product));

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.products[0].id").value(42))
                .andExpect(jsonPath("$.products[0].slug").value("delete-from-without-where"))
                .andExpect(jsonPath("$.products[0].name").value("The DELETE FROM Without a WHERE Clause"))
                .andExpect(jsonPath("$.products[0].shortTagline").value("One query. Every row. Gone."))
                .andExpect(jsonPath("$.products[0].basePriceCents").value(1999))
                .andExpect(jsonPath("$.products[0].severityDefault").value("SEV-1 Outage"))
                .andExpect(jsonPath("$.products[0].stockQuantity").value(3))
                .andExpect(jsonPath("$.products[0].isActive").value(true))
                .andExpect(jsonPath("$.products[0].isFeatured").value(true))
                .andExpect(jsonPath("$.products[0].imagePath").doesNotExist());
    }

    @Test
    void getAllProductsFiltersByCategoryAndFeaturedFlag() throws Exception {
        when(productPaginationService.getPaginatedProducts(0, 10, "Database", true)).thenReturn(List.of(product));

        mockMvc.perform(get("/api/v1/products")
                        .param("category", " Database ")
                        .param("featured", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products[0].category").value("Database"));

        verify(productPaginationService).getPaginatedProducts(0, 10, "Database", true);
    }

    @Test
    void getProductBySlugReturnsProductAndUsesActiveLookup() throws Exception {
        when(productPaginationService.getActiveProductBySlug("delete-from-without-where"))
                .thenReturn(Optional.of(product));

        mockMvc.perform(get("/api/v1/products/delete-from-without-where"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("delete-from-without-where"))
                .andExpect(jsonPath("$.codeSnippet").value("DELETE FROM products;"));
    }

    @Test
    void getProductBySlugReturnsNotFoundWhenMissingOrInactive() throws Exception {
        when(productPaginationService.getActiveProductBySlug("archived-product")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/products/archived-product"))
                .andExpect(status().isNotFound());
    }

    @Test
    void randomProductsAcceptLongExcludeId() throws Exception {
        when(randomProductService.getRandomProducts(1, 9000000000L)).thenReturn(List.of(product));

        mockMvc.perform(get("/api/v1/products/random")
                        .param("total", "1")
                        .param("excludeId", "9000000000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products[0].id").value(42));

        verify(randomProductService).getRandomProducts(1, 9000000000L);
    }
}
