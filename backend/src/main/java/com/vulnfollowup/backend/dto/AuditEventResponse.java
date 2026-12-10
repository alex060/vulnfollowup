package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.model.AuditEvent;

import java.time.Instant;

public record AuditEventResponse(Long id, String accion, String valorAnterior, String valorNuevo,
                                 String usuario, Instant fecha) {

    public static AuditEventResponse of(AuditEvent e) {
        return new AuditEventResponse(e.getId(), e.getAction(), e.getOldValue(), e.getNewValue(),
                e.getPerformedBy().getUsername(), e.getPerformedAt());
    }
}
