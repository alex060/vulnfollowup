package com.vulnfollowup.backend.dto;

public record ImportResultResponse(
        int importedCount,
        String message
) {
}
