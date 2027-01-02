package com.products.productservice.repository;

import com.products.productservice.model.Clipping;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClippingRepository extends JpaRepository<Clipping, Long> {

    @Query(value = """
            SELECT * FROM public.clippings
            WHERE created_by = :createdBy
            ORDER BY created_at DESC, id DESC
            LIMIT :limit OFFSET :offset
            """, nativeQuery = true)
    List<Clipping> findByCreatedByOrderByCreatedAtDescIdDesc(
            @Param("createdBy") UUID createdBy,
            @Param("limit") int limit,
            @Param("offset") int offset);

    Optional<Clipping> findByIdAndCreatedBy(Long id, UUID createdBy);
}
