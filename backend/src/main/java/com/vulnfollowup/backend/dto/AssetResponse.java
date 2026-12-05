package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.model.Asset;

public record AssetResponse(
        Long id,
        String nombre,
        String tipo,
        String responsable,
        String entorno,
        String estado,
        Long providerId,
        String providerNombre
) {
    public static AssetResponse fromEntity(Asset asset) {
        Long provId = asset.getProvider() != null ? asset.getProvider().getId() : null;
        String provName = asset.getProvider() != null ? asset.getProvider().getName() : null;
        return new AssetResponse(
                asset.getId(),
                asset.getName(),
                asset.getType(),
                asset.getResponsible(),
                asset.getEnvironment(),
                asset.getStatus(),
                provId,
                provName
        );
    }
}