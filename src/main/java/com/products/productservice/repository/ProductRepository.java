package com.products.productservice.repository;

import com.products.productservice.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Integer> {

    List<Product> findByIdBetween(int start, int end);

    List<Product> findByIdLessThan(int id);

    @Query(value = "SELECT * FROM products WHERE id != :excludeId ORDER BY RANDOM() LIMIT :limit", nativeQuery = true)
    List<Product> findRandomProducts(@Param("limit") int limit, @Param("excludeId") Integer excludeId);
}
