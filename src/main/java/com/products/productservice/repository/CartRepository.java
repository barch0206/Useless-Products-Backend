package com.products.productservice.repository;

import com.products.productservice.model.Cart;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CartRepository extends JpaRepository<Cart, UUID> {

    Optional<Cart> findByUserId(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cart c where c.userId = :userId")
    Optional<Cart> findByUserIdForUpdate(@Param("userId") UUID userId);

    @Modifying
    @Query(value = """
            INSERT INTO public.carts (id, user_id, created_at, updated_at)
            VALUES (gen_random_uuid(), :userId, now(), now())
            ON CONFLICT (user_id) DO NOTHING
            """, nativeQuery = true)
    void createIfMissing(@Param("userId") UUID userId);
}
