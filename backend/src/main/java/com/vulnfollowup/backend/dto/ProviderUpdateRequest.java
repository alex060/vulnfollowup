package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Todos los campos son opcionales: solo se cambian los que llegan. */
public record ProviderUpdateRequest(
        @Size(max = 100) String nombre,
        @Size(max = 150) String servicio,
        String criticidad,
        @Size(max = 50) String contratoReferencia,
        @Size(max = 150) String contacto,
        LocalDate ultimaRevision,
        Boolean activo
) {
}
