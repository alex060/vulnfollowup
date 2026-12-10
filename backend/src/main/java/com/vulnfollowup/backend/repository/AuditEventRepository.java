package com.vulnfollowup.backend.repository;

import com.vulnfollowup.backend.model.AuditEvent;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {

    @EntityGraph(attributePaths = "performedBy")
    List<AuditEvent> findByEntityTypeAndEntityIdOrderByPerformedAtAscIdAsc(String entityType, String entityId);
}
