package com.products.productservice.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.products.productservice.config.AuthProperties;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

class AuthTokenServiceTest {

    @Test
    void accessTokenContainsValidIssuerSubjectAndExpiry() {
        SecretKey key = new SecretKeySpec(
                "test-secret-that-is-long-enough-for-hmac".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                "HmacSHA256");
        AuthProperties properties = new AuthProperties(
                "test-secret-that-is-long-enough-for-hmac",
                Duration.ofMinutes(15),
                Duration.ofDays(30));
        AuthTokenService tokenService = new AuthTokenService(
                new NimbusJwtEncoder(new ImmutableSecret<>(key)),
                properties);
        JwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        UUID userId = UUID.randomUUID();

        var decoded = decoder.decode(tokenService.createAccessToken(userId, "admin"));

        assertThat(decoded.getIssuer().toString()).isEqualTo(AuthTokenService.ISSUER);
        assertThat(decoded.getSubject()).isEqualTo(userId.toString());
        assertThat(decoded.getClaimAsStringList("roles")).containsExactly("ADMIN");
        assertThat(decoded.getExpiresAt()).isAfter(Instant.now());
        assertThat(tokenService.accessTokenTtlSeconds()).isEqualTo(900);
    }

    @Test
    void passwordEncoderProducesVerifiableNonReversibleHashes() {
        Argon2PasswordEncoder encoder = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
        String password = "a-long-password";

        String hash = encoder.encode(password);

        assertThat(hash).isNotEqualTo(password);
        assertThat(encoder.matches(password, hash)).isTrue();
        assertThat(encoder.matches("wrong-password", hash)).isFalse();
    }
}
