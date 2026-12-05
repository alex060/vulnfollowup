package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.Size;

public record AssetUpdateRequest(
        @Size(max = 120) String nombre,
        @Size(max = 30) String tipo,
        @Size(max = 100) String responsable,
        @Size(max = 20) String entorno,
        @Size(max = 10) String estado,
        Long providerId
) {
}