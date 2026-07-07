package com.inferris.common.domain.punishment;

import java.util.UUID;

public record Punishment(
        UUID id,
        UUID subjectActorId,
        UUID issuerActorId,
        UUID serverOriginId,
        String type,
        String reason,
        boolean isSilent,
        boolean isActive,
        String endsAtMs,
        String note,
        String liftedCause,
        String liftedAtMs,
        UUID liftedByActorId,
        String liftNote,
        String createdAtMs,
        String updatedAtMs
) {
}
