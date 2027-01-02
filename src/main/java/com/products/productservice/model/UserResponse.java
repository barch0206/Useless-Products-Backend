package com.products.productservice.model;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String displayName,
        Instant emailVerifiedAt,
        Instant createdAt,
        String userRole
    ) {

    public static UserResponse from(UserAccount user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getEmailVerifiedAt(),
                user.getCreatedAt(),
                user.getUserRole()
            );
    }
}
