package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CvssAssessmentRequest(
        @NotBlank(message = "La version CVSS es obligatoria")
        String cvssVersion,

        @NotBlank(message = "El vector CVSS es obligatorio")
        @Size(max = 100)
        String cvssVector,

        @NotNull(message = "El score es obligatorio")
        @DecimalMin(value = "0.0", message = "El score debe estar entre 0 y 10")
        @DecimalMax(value = "10.0", message = "El score debe estar entre 0 y 10")
        @Digits(integer = 2, fraction = 1, message = "El score admite un solo decimal")
        BigDecimal score,

        // Opcional: si el cliente la envia debe coincidir; si la omite se calcula en backend
        String severidad
) {
}
