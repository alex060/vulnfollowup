package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AssetCreateRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120)
        String nombre,

        @NotBlank(message = "El tipo es obligatorio")
        @Size(max = 30)
        String tipo,

        @NotBlank(message = "El responsable es obligatorio")
        @Size(max = 100)
        String responsable,

        @NotBlank(message = "El entorno es obligatorio")
        @Size(max = 20)
        String entorno,

        Long providerId
) {
}