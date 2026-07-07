package com.inferris.common.domain.report;

import java.util.UUID;

public record Report(
        UUID id,
        UUID reporterActorId,
        UUID subjectActorId,
        String selectedReason,
        String reasonDescription,
        String status,
        String severity,
        String resolution,
        UUID originServerId,
        UUID assignedToActorId,
        UUID triagedByActorId,
        String triagedAtMs,
        UUID closedByActorId,
        String closedAtMs,
        String resolutionNote,
        String createdAtMs,
        String updatedAtMs
) {
}
