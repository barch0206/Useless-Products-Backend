package com.products.productservice.service;

import com.products.productservice.config.AuthProperties;
import com.products.productservice.model.AuthResponse;
import com.products.productservice.model.AuthSession;
import com.products.productservice.model.LoginRequest;
import com.products.productservice.model.RegisterRequest;
import com.products.productservice.model.UserAccount;
import com.products.productservice.model.UserResponse;
import com.products.productservice.repository.AuthSessionRepository;
import com.products.productservice.repository.UserAccountRepository;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private static final int REFRESH_TOKEN_BYTES = 32;

    private final UserAccountRepository userRepository;
    private final AuthSessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthTokenService tokenService;
    private final AuthProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            UserAccountRepository userRepository,
            AuthSessionRepository sessionRepository,
            PasswordEncoder passwordEncoder,
            AuthTokenService tokenService,
            AuthProperties properties) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.properties = properties;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        UserAccount user = new UserAccount(
                email,
                passwordEncoder.encode(request.password()),
                normalizeDisplayName(request.displayName()));
        try {
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            if (isEmailUniqueViolation(exception)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "An account with this email already exists.", exception);
            }
            throw exception;
        }
        return createSession(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        UserAccount user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())
                || user.getDisabledAt() != null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }
        return createSession(user);
    }

    @Transactional
    public AuthResponse refresh(String rawRefreshToken) {
        String tokenHash = hashRefreshToken(rawRefreshToken);
        AuthSession session = sessionRepository.findByRefreshTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token."));
        Instant now = Instant.now();
        if (session.getRevokedAt() != null || !session.getExpiresAt().isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token.");
        }

        UserAccount user = userRepository.findById(session.getUserId())
                .filter(account -> account.getDisabledAt() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token."));

        String nextRefreshToken = newRefreshToken();
        session.rotate(
                hashRefreshToken(nextRefreshToken),
                now.plus(properties.refreshTokenTtl()),
                now);
        return authResponse(user, nextRefreshToken);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        sessionRepository.findByRefreshTokenHash(hashRefreshToken(rawRefreshToken))
                .filter(session -> session.getRevokedAt() == null)
                .ifPresent(session -> session.revoke(Instant.now()));
    }

    @Transactional
    public UserResponse getCurrentUser(UUID userId) {
        UserAccount user = userRepository.findById(userId)
                .filter(account -> account.getDisabledAt() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User is not available."));
        return UserResponse.from(user);
    }

    private AuthResponse createSession(UserAccount user) {
        Instant now = Instant.now();
        String refreshToken = newRefreshToken();
        AuthSession session = new AuthSession(
                user.getId(),
                hashRefreshToken(refreshToken),
                now.plus(properties.refreshTokenTtl()),
                now);
        sessionRepository.save(session);
        return authResponse(user, refreshToken);
    }

    private AuthResponse authResponse(UserAccount user, String refreshToken) {
        return new AuthResponse(
                tokenService.createAccessToken(user.getId(), user.getUserRole()),
                refreshToken,
                "Bearer",
                tokenService.accessTokenTtlSeconds(),
                UserResponse.from(user));
    }

    private String newRefreshToken() {
        byte[] tokenBytes = new byte[REFRESH_TOKEN_BYTES];
        secureRandom.nextBytes(tokenBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
    }

    private String hashRefreshToken(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeDisplayName(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            return null;
        }
        return displayName.trim();
    }

    private boolean isEmailUniqueViolation(DataIntegrityViolationException exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException constraintException) {
                return "users_email_lower_unique".equals(constraintException.getConstraintName());
            }
            cause = cause.getCause();
        }
        return false;
    }
}
