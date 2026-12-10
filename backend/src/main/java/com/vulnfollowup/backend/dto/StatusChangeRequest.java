package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Cuerpo de PATCH /api/vulnerabilities/{id}/status (contrato en docs/api/README.md). */
public record StatusChangeRequest(
        @NotBlank String nuevoEstado,
        @Size(max = 100) String responsable,
        LocalDate fechaObjetivo,
        @Size(max = 4000) String evidencia,
        @NotNull Integer versionActual
) {
}
