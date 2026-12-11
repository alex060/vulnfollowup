package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ProviderCreateRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100)
        String nombre,
        @NotBlank(message = "El servicio es obligatorio")
        @Size(max = 150)
        String servicio,
        @NotBlank(message = "La criticidad es obligatoria (BAJA, MEDIA o ALTA)")
        String criticidad,
        @Size(max = 50) String contratoReferencia,
        @Size(max = 150) String contacto,
        LocalDate ultimaRevision
) {
}
