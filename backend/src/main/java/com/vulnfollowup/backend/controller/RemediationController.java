package com.vulnfollowup.backend.controller;

import com.vulnfollowup.backend.dto.*;
import com.vulnfollowup.backend.service.RemediationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** T09: remediacion, comentarios con evidencia e historial de auditoria de una vulnerabilidad. */
@RestController
@RequestMapping("/api/vulnerabilities/{id}")
public class RemediationController {

    private final RemediationService remediationService;

    public RemediationController(RemediationService remediationService) {
        this.remediationService = remediationService;
    }

    @PatchMapping("/status")
    public ResponseEntity<VulnerabilityResponse> changeStatus(
            @PathVariable String id,
            @Valid @RequestBody StatusChangeRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(remediationService.changeStatus(id, request, authentication.getName()));
    }

    @GetMapping("/comments")
    public ResponseEntity<List<CommentResponse>> comments(@PathVariable String id) {
        return ResponseEntity.ok(remediationService.comments(id));
    }

    @PostMapping("/comments")
    public ResponseEntity<CommentResponse> addComment(
            @PathVariable String id,
            @Valid @RequestBody CommentCreateRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(remediationService.addComment(id, request, authentication.getName()));
    }

    @GetMapping("/history")
    public ResponseEntity<List<AuditEventResponse>> history(@PathVariable String id) {
        return ResponseEntity.ok(remediationService.history(id));
    }
}
