package com.products.productservice.repository;

import com.products.productservice.model.Clipping;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClippingRepository extends JpaRepository<Clipping, Long> {

    // The id tie-breaker makes the newest-first limit deterministic for matching timestamps.
    List<Clipping> findTop20ByCreatedByOrderByCreatedAtDescIdDesc(UUID createdBy);

    Optional<Clipping> findByIdAndCreatedBy(Long id, UUID createdBy);
}
