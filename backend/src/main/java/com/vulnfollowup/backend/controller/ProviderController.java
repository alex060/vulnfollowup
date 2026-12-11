package com.vulnfollowup.backend.controller;

import com.vulnfollowup.backend.dto.ProviderCreateRequest;
import com.vulnfollowup.backend.dto.ProviderReportResponse;
import com.vulnfollowup.backend.dto.ProviderResponse;
import com.vulnfollowup.backend.dto.ProviderUpdateRequest;
import com.vulnfollowup.backend.service.ProviderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Lectura: los tres roles. Alta y edicion: solo ADMIN (se comprueba en SecurityConfig, en el servidor).
 */
@RestController
@RequestMapping("/api/providers")
public class ProviderController {

    private final ProviderService providerService;

    public ProviderController(ProviderService providerService) {
        this.providerService = providerService;
    }

    @GetMapping
    public ResponseEntity<List<ProviderResponse>> list() {
        return ResponseEntity.ok(providerService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProviderResponse> detail(@PathVariable Long id) {
        return ResponseEntity.ok(providerService.findById(id));
    }

    @PostMapping
    public ResponseEntity<ProviderResponse> create(@Valid @RequestBody ProviderCreateRequest request,
                                                   Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(providerService.create(request, authentication.getName()));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ProviderResponse> update(@PathVariable Long id,
                                                   @Valid @RequestBody ProviderUpdateRequest request,
                                                   Authentication authentication) {
        return ResponseEntity.ok(providerService.update(id, request, authentication.getName()));
    }

    @GetMapping("/{id}/report")
    public ResponseEntity<ProviderReportResponse> report(@PathVariable Long id) {
        return ResponseEntity.ok(providerService.report(id));
    }
}
