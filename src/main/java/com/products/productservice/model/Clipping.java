package com.products.productservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "clippings", schema = "public")
public class Clipping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "type", columnDefinition = "text")
    private String type;

    @Column(name = "content", columnDefinition = "text")
    private String content;

    protected Clipping() {
    }

    public Clipping(UUID createdBy, String type, String content) {
        this.createdBy = createdBy;
        this.type = type;
        this.content = content;
    }

    public Long getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public String getType() {
        return type;
    }

    public String getContent() {
        return content;
    }

    public void update(String type, String content) {
        this.type = type;
        this.content = content;
    }
}
