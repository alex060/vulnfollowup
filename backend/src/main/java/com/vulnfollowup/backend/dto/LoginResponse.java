package com.vulnfollowup.backend.dto;

public record LoginResponse(
        String username,
        String role,
        String token,
        String type,
        boolean authenticated
) {
}
