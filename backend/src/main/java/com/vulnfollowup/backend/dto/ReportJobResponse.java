package com.vulnfollowup.backend.dto;

import java.time.OffsetDateTime;

public record ReportJobResponse(long id, String status, OffsetDateTime createdAt,
                                OffsetDateTime finishedAt, int recordsProcessed, String message) {
}
