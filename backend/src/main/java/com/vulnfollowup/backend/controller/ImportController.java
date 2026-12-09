package com.vulnfollowup.backend.controller;

import com.vulnfollowup.backend.dto.ImportResultResponse;
import com.vulnfollowup.backend.dto.VulnerabilityCreateRequest;
import com.vulnfollowup.backend.service.ImportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/imports")
public class ImportController {

    private final ImportService importService;

    public ImportController(ImportService importService) {
        this.importService = importService;
    }

    @PostMapping("/vulnerabilities")
    public ResponseEntity<ImportResultResponse> importVulnerabilities(
            @RequestBody List<@Valid VulnerabilityCreateRequest> items,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(importService.importVulnerabilities(items, authentication.getName()));
    }
}
