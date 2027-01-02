package com.products.productservice.controller;

import com.products.productservice.model.ClippingRequest;
import com.products.productservice.model.ClippingResponse;
import com.products.productservice.service.ClippingService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "${app.allowed.origins}")
@PreAuthorize("hasRole('ADMIN')")
public class ClippingController {

    private final ClippingService clippingService;

    public ClippingController(ClippingService clippingService) {
        this.clippingService = clippingService;
    }

    @GetMapping("/clippings")
    public List<ClippingResponse> getClippings(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(name = "offset", defaultValue = "0") int offset,
            @RequestParam(name = "limit", defaultValue = "20") int limit) {
        if (limit > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Limit is too high. Maximum allowed is 20.");
        }
        if (limit <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Limit must be greater than 0.");
        }
        if (offset < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Offset cannot be negative.");
        }
        return clippingService.getClippings(currentUserId(jwt), offset, limit);
    }

    @PostMapping("/clippings")
    public ResponseEntity<Void> addClipping(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ClippingRequest request) {
        clippingService.addClipping(currentUserId(jwt), request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PutMapping("/clippings/{clippingId}")
    public ResponseEntity<Void> updateClipping(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long clippingId,
            @Valid @RequestBody ClippingRequest request) {
        clippingService.updateClipping(currentUserId(jwt), clippingId, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/clippings/{clippingId}")
    public ResponseEntity<Void> deleteClipping(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long clippingId) {
        clippingService.deleteClipping(currentUserId(jwt), clippingId);
        return ResponseEntity.noContent().build();
    }

    private UUID currentUserId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
