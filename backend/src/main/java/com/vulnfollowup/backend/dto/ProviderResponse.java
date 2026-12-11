package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.model.Provider;

import java.time.LocalDate;

public record ProviderResponse(
        Long id,
        String nombre,
        String servicio,
        String criticidad,
        String contratoReferencia,
        String contacto,
        LocalDate ultimaRevision,
        boolean activo,
        boolean revisionPendiente
) {
    public static ProviderResponse of(Provider p, boolean revisionPendiente) {
        return new ProviderResponse(p.getId(), p.getName(), p.getService(), p.getCriticality(),
                p.getContractReference(), p.getContact(), p.getLastReview(), p.isActive(), revisionPendiente);
    }
}
