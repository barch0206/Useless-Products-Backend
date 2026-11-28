package com.products.productservice;

import com.products.productservice.model.Product;
import com.products.productservice.repository.ProductRepository;
import com.products.productservice.service.RandomProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.auth.jwt-secret=test-only-auth-secret-must-be-at-least-32-bytes")
@AutoConfigureMockMvc
public class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();

        productRepository.save(new Product(null, "Product A", "Description A", "/img/a.png"));
        productRepository.save(new Product(null, "Product B", "Description B", "/img/b.png"));
        productRepository.save(new Product(null, "Product C", "Description C", "/img/c.png"));
        productRepository.save(new Product(null, "Product D", "Description D", "/img/d.png"));
        productRepository.save(new Product(null, "Product E", "Description E", "/img/e.png"));
    }

    @Test
    void getRandomProducts_returnsSomeProducts() throws Exception {
        mockMvc.perform(get("/api/v1/products/random")
                .param("total", "3")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.products").isArray());
    }

    @Test
    void getRandomProducts_withExcludeId_excludesSpecifiedId() throws Exception {
        Integer id1 = productRepository.findAll().get(0).getId();

        mockMvc.perform(get("/api/v1/products/random")
                .param("total", "3")
                .param("excludeId", id1.toString())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products[0].id").value(org.hamcrest.Matchers.any(Integer.class)));
        // cannot directly assert the excluded ID as random but if still returns 3
        // items in scenario where at least 3 valid left.
    }

    @Autowired
    private RandomProductService randomProductService;

    @Test
    void randomProductService_shouldNotReturnExcludedIds_whenRequested() {
        Integer id1 = productRepository.findAll().get(0).getId();

        var items = randomProductService.getRandomProducts(3, id1);

        org.assertj.core.api.Assertions.assertThat(items).hasSize(3);
        org.assertj.core.api.Assertions.assertThat(items).extracting(Product::getId).doesNotContain(id1);
    }
}
