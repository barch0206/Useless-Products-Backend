package com.products.productservice.model;

public class ProductResponseDto {

    private Integer id;
    private String productName;
    private String description;
    private String imagePath;

    public ProductResponseDto() {
    }

    public ProductResponseDto(Integer id, String productName, String description, String imagePath) {
        this.id = id;
        this.productName = productName;
        this.description = description;
        this.imagePath = imagePath;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }
}
