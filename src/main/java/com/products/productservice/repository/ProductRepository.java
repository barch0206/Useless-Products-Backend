package com.products.productservice.repository;

import com.products.productservice.model.Product;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id IN :ids ORDER BY p.id")
    List<Product> findAllByIdInOrderByIdForUpdate(@Param("ids") List<Long> ids);

    @Query(value = """
            SELECT * FROM public.products
            WHERE is_active = true AND id <> :excludeId
            ORDER BY RANDOM()
            LIMIT :limit
            """, nativeQuery = true)
    List<Product> findRandomProducts(@Param("limit") int limit, @Param("excludeId") long excludeId);

    @Query("SELECT p FROM Product p WHERE " +
            "p.isActive = true AND (" +
            "LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(p.slug) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(p.shortTagline) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(p.description) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(p.category) LIKE LOWER(CONCAT('%', :query, '%')))")
    List<Product> searchProducts(@Param("query") String query, Pageable pageable);

    Optional<Product> findBySlugAndIsActiveTrue(String slug);

    Optional<Product> findByIdAndIsActiveTrue(Long id);

    @Query(value = """
            SELECT * FROM public.products
            WHERE is_active = true
              AND (:category IS NULL OR category = :category)
              AND (:featured IS NULL OR is_featured = :featured)
            ORDER BY id
            LIMIT :limit OFFSET :offset
            """, nativeQuery = true)
    List<Product> findAllWithOffset(
            @Param("limit") int limit,
            @Param("offset") int offset,
            @Param("category") String category,
            @Param("featured") Boolean featured);
}
