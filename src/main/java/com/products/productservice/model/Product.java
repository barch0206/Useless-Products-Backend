package com.products.productservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

@Entity
@Table(
        name = "products",
        schema = "public",
        indexes = {
                @Index(name = "products_slug_idx", columnList = "slug", unique = true),
                @Index(name = "products_category_idx", columnList = "category")
        })
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false, length = 255)
    private String slug;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false, length = 255)
    private String name;

    @NotBlank
    @Size(max = 255)
    @Column(name = "short_tagline", nullable = false, length = 255)
    private String shortTagline;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @NotBlank
    @Size(max = 120)
    @Column(nullable = false, length = 120)
    private String category;

    @Min(0)
    @Column(name = "base_price_cents", nullable = false)
    private int basePriceCents;

    @Column(name = "code_snippet", columnDefinition = "text")
    private String codeSnippet;

    @NotBlank
    @Pattern(regexp = "Minor Annoyance|SEV-1 Outage|Resume-Generating")
    @Column(name = "severity_default", nullable = false, length = 40)
    private String severityDefault = "Minor Annoyance";

    @Min(0)
    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "is_featured", nullable = false)
    private boolean isFeatured;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Product() {
    }

    public Product(
            Long id,
            String slug,
            String name,
            String shortTagline,
            String description,
            String category,
            int basePriceCents,
            String codeSnippet,
            String severityDefault,
            int stockQuantity,
            boolean isActive,
            boolean isFeatured,
            Instant createdAt,
            Instant updatedAt) {
        this.id = id;
        this.slug = slug;
        this.name = name;
        this.shortTagline = shortTagline;
        this.description = description;
        this.category = category;
        this.basePriceCents = basePriceCents;
        this.codeSnippet = codeSnippet;
        this.severityDefault = severityDefault;
        this.stockQuantity = stockQuantity;
        this.isActive = isActive;
        this.isFeatured = isFeatured;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getName() {
        return name;
    }

    public String getShortTagline() {
        return shortTagline;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public int getBasePriceCents() {
        return basePriceCents;
    }

    public String getCodeSnippet() {
        return codeSnippet;
    }

    public String getSeverityDefault() {
        return severityDefault;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void decreaseStockQuantity(int quantity) {
        if (quantity < 0 || quantity > stockQuantity) {
            throw new IllegalArgumentException("Stock decrement must be between zero and available stock.");
        }
        stockQuantity -= quantity;
    }

    public boolean isActive() {
        return isActive;
    }

    public boolean isFeatured() {
        return isFeatured;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
