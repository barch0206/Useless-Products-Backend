package com.products.productservice.model;

import java.util.List;

public class RandomProductsResponseDto {

    private int total;
    private List<ProductResponseDto> products;

    public RandomProductsResponseDto() {
    }

    public RandomProductsResponseDto(int total, List<ProductResponseDto> products) {
        this.total = total;
        this.products = products;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public List<ProductResponseDto> getProducts() {
        return products;
    }

    public void setProducts(List<ProductResponseDto> products) {
        this.products = products;
    }
}
