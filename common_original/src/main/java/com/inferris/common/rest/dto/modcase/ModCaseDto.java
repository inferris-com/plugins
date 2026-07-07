package com.inferris.common.rest.dto.modcase;

import java.util.List;
import java.util.UUID;

public final class ModCaseDto {
    private ModCaseDto() {
    }

    public record ModCaseResponse(
            UUID id,
            String title,
            String description,
            UUID openedByActorId,
            UUID assignedToActorId,
            UUID closedByActorId,
            UUID originServerId,
            String status,
            String severity,
            String resolution,
            boolean isSticky,
            String openedAtMs,
            String closedAtMs,
            String updatedAtMs
    ) {
    }

    public record CreateModCaseRequest(
            String title,
            String description,
            UUID assignedToActorId,
            UUID originServerId,
            String severity,
            Boolean isSticky,
            UUID relatedReportId,
            List<CreateModCaseActorRequest> actors
    ) {
    }

    public record UpdateModCaseRequest(
            String title,
            String description,
            UUID assignedToActorId,
            String status,
            String severity,
            String resolution,
            Boolean isSticky
    ) {
    }

    public record ModCaseActorResponse(
            UUID id,
            UUID caseId,
            UUID actorId,
            String role,
            UUID addedByActorId,
            String addedAtMs,
            String note
    ) {
    }

    public record CreateModCaseActorRequest(
            UUID actorId,
            String role,
            String note
    ) {
    }
}
