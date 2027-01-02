package com.products.productservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.products.productservice.model.Clipping;
import com.products.productservice.model.ClippingRequest;
import com.products.productservice.model.ClippingResponse;
import com.products.productservice.repository.ClippingRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ClippingServiceTest {

    @Mock
    private ClippingRepository clippingRepository;

    private ClippingService clippingService;

    @BeforeEach
    void setUp() {
        clippingService = new ClippingService(clippingRepository);
    }

    @Test
    void getClippingsReturnsUserScopedRecordsFromNewestFirstPage() {
        UUID userId = UUID.randomUUID();
        Clipping first = new Clipping(userId, "article", "first");
        Clipping second = new Clipping(userId, "quote", "second");
        when(clippingRepository.findByCreatedByOrderByCreatedAtDescIdDesc(userId, 5, 10))
                .thenReturn(List.of(first, second));

        List<ClippingResponse> response = clippingService.getClippings(userId, 10, 5);

        assertThat(response)
                .extracting(ClippingResponse::content)
                .containsExactly("first", "second");
        verify(clippingRepository).findByCreatedByOrderByCreatedAtDescIdDesc(userId, 5, 10);
    }

    @Test
    void addClippingAssociatesRequestWithAuthenticatedUser() {
        UUID userId = UUID.randomUUID();
        ClippingRequest request = new ClippingRequest("article", "saved content");

        clippingService.addClipping(userId, request);

        ArgumentCaptor<Clipping> clippingCaptor = ArgumentCaptor.forClass(Clipping.class);
        verify(clippingRepository).save(clippingCaptor.capture());
        assertThat(clippingCaptor.getValue().getCreatedBy()).isEqualTo(userId);
        assertThat(clippingCaptor.getValue().getType()).isEqualTo("article");
        assertThat(clippingCaptor.getValue().getContent()).isEqualTo("saved content");
    }

    @Test
    void updateClippingChangesOwnedRecord() {
        UUID userId = UUID.randomUUID();
        Long clippingId = 10L;
        Clipping clipping = new Clipping(userId, "article", "old content");
        when(clippingRepository.findByIdAndCreatedBy(clippingId, userId)).thenReturn(Optional.of(clipping));

        clippingService.updateClipping(userId, clippingId, new ClippingRequest("quote", "new content"));

        assertThat(clipping.getType()).isEqualTo("quote");
        assertThat(clipping.getContent()).isEqualTo("new content");
        verify(clippingRepository).save(clipping);
    }

    @Test
    void updateClippingReturnsNotFoundWhenRecordIsNotOwnedByUser() {
        UUID userId = UUID.randomUUID();
        Long clippingId = 10L;
        when(clippingRepository.findByIdAndCreatedBy(clippingId, userId)).thenReturn(Optional.empty());

        assertNotFound(() -> clippingService.updateClipping(
                userId, clippingId, new ClippingRequest("quote", "new content")));

        verify(clippingRepository, never()).save(any(Clipping.class));
    }

    @Test
    void deleteClippingDeletesOnlyOwnedRecord() {
        UUID userId = UUID.randomUUID();
        Long clippingId = 10L;
        Clipping clipping = new Clipping(userId, "article", "content");
        when(clippingRepository.findByIdAndCreatedBy(clippingId, userId)).thenReturn(Optional.of(clipping));

        clippingService.deleteClipping(userId, clippingId);

        verify(clippingRepository).delete(clipping);
    }

    @Test
    void deleteClippingReturnsNotFoundWhenRecordIsNotOwnedByUser() {
        UUID userId = UUID.randomUUID();
        Long clippingId = 10L;
        when(clippingRepository.findByIdAndCreatedBy(clippingId, userId)).thenReturn(Optional.empty());

        assertNotFound(() -> clippingService.deleteClipping(userId, clippingId));

        verify(clippingRepository, never()).delete(any(Clipping.class));
    }

    private void assertNotFound(ThrowingCallable action) {
        assertThatThrownBy(action)
                .isInstanceOfSatisfying(ResponseStatusException.class, exception ->
                        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
