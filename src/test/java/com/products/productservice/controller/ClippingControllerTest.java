package com.products.productservice.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.products.productservice.model.ClippingRequest;
import com.products.productservice.model.ClippingResponse;
import com.products.productservice.service.ClippingService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

class ClippingControllerTest {

    private RecordingClippingService clippingService;
    private ClippingController clippingController;

    @BeforeEach
    void setUp() {
        clippingService = new RecordingClippingService();
        clippingController = new ClippingController(clippingService);
    }

    @Test
    void getClippingsUsesAuthenticatedUser() {
        UUID userId = UUID.randomUUID();
        List<ClippingResponse> clippings = List.of(
                new ClippingResponse(1L, Instant.now(), "article", "saved"));
        clippingService.clippings = clippings;

        assertThat(clippingController.getClippings(jwt(userId), 10, 5)).isEqualTo(clippings);
        assertThat(clippingService.userId).isEqualTo(userId);
        assertThat(clippingService.offset).isEqualTo(10);
        assertThat(clippingService.limit).isEqualTo(5);
    }

    @Test
    void getClippingsRejectsInvalidPagination() {
        UUID userId = UUID.randomUUID();

        assertThatThrownBy(() -> clippingController.getClippings(jwt(userId), -1, 5))
                .isInstanceOfSatisfying(ResponseStatusException.class, exception ->
                        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThatThrownBy(() -> clippingController.getClippings(jwt(userId), 0, 0))
                .isInstanceOfSatisfying(ResponseStatusException.class, exception ->
                        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void addClippingReturnsCreatedAndUsesAuthenticatedUser() {
        UUID userId = UUID.randomUUID();
        ClippingRequest request = new ClippingRequest("article", "saved");

        assertThat(clippingController.addClipping(jwt(userId), request).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);

        assertThat(clippingService.userId).isEqualTo(userId);
        assertThat(clippingService.request).isEqualTo(request);
    }

    @Test
    void updateClippingPassesRequestAndAuthenticatedUser() {
        UUID userId = UUID.randomUUID();
        ClippingRequest request = new ClippingRequest("quote", "updated");

        assertThat(clippingController.updateClipping(jwt(userId), 3L, request).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);

        assertThat(clippingService.userId).isEqualTo(userId);
        assertThat(clippingService.clippingId).isEqualTo(3L);
        assertThat(clippingService.request).isEqualTo(request);
    }

    @Test
    void deleteClippingReturnsNoContentAndUsesAuthenticatedUser() {
        UUID userId = UUID.randomUUID();

        assertThat(clippingController.deleteClipping(jwt(userId), 3L).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);

        assertThat(clippingService.userId).isEqualTo(userId);
        assertThat(clippingService.clippingId).isEqualTo(3L);
    }

    private Jwt jwt(UUID userId) {
        Instant now = Instant.now();
        return Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .subject(userId.toString())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(60))
                .build();
    }

    private static class RecordingClippingService extends ClippingService {

        private List<ClippingResponse> clippings = List.of();
        private UUID userId;
        private int offset;
        private int limit;
        private Long clippingId;
        private ClippingRequest request;

        RecordingClippingService() {
            super(null);
        }

        @Override
        public List<ClippingResponse> getClippings(UUID userId, int offset, int limit) {
            this.userId = userId;
            this.offset = offset;
            this.limit = limit;
            return clippings;
        }

        @Override
        public void addClipping(UUID userId, ClippingRequest request) {
            this.userId = userId;
            this.request = request;
        }

        @Override
        public void updateClipping(UUID userId, Long clippingId, ClippingRequest request) {
            this.userId = userId;
            this.clippingId = clippingId;
            this.request = request;
        }

        @Override
        public void deleteClipping(UUID userId, Long clippingId) {
            this.userId = userId;
            this.clippingId = clippingId;
        }
    }
}
