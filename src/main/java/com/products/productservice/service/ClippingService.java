package com.products.productservice.service;

import com.products.productservice.model.Clipping;
import com.products.productservice.model.ClippingRequest;
import com.products.productservice.model.ClippingResponse;
import com.products.productservice.repository.ClippingRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ClippingService {

    private final ClippingRepository clippingRepository;

    public ClippingService(ClippingRepository clippingRepository) {
        this.clippingRepository = clippingRepository;
    }

    @Transactional(readOnly = true)
    public List<ClippingResponse> getClippings(UUID userId, int offset, int limit) {
        return clippingRepository.findByCreatedByOrderByCreatedAtDescIdDesc(userId, limit, offset).stream()
                .map(ClippingResponse::from)
                .toList();
    }

    @Transactional
    public void addClipping(UUID userId, ClippingRequest request) {
        clippingRepository.save(new Clipping(userId, request.type(), request.content()));
    }

    @Transactional
    public void updateClipping(UUID userId, Long clippingId, ClippingRequest request) {
        Clipping clipping = getOwnedClipping(userId, clippingId);
        clipping.update(request.type(), request.content());
        clippingRepository.save(clipping);
    }

    @Transactional
    public void deleteClipping(UUID userId, Long clippingId) {
        clippingRepository.delete(getOwnedClipping(userId, clippingId));
    }

    private Clipping getOwnedClipping(UUID userId, Long clippingId) {
        return clippingRepository.findByIdAndCreatedBy(clippingId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Clipping not found."));
    }
}
