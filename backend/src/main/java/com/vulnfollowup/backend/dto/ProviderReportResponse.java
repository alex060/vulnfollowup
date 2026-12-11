package com.vulnfollowup.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Informe de un proveedor (GET /api/providers/{id}/report). Se calcula siempre desde los datos actuales:
 * no hay ninguna casilla de riesgo guardada que pueda quedarse desactualizada.
 */
public record ProviderReportResponse(
        Long providerId,
        String nombre,
        String criticidad,
        LocalDate ultimaRevision,
        boolean revisionPendiente,
        boolean enRiesgo,
        String nivelRiesgoCalculado,
        int totalActivos,
        int totalVulnerabilidadesPendientes,
        int vulnerabilidadesCriticas,
        List<ActivoItem> activos,
        List<PendienteItem> pendientes
) {
    public record ActivoItem(Long id, String nombre, String entorno) {
    }

    public record PendienteItem(String id, String titulo, String estado, String severidad,
                                BigDecimal score, LocalDate fechaObjetivo, List<String> activosAfectados) {
    }
}
