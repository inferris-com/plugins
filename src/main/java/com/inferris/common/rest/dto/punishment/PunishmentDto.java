package com.inferris.common.rest.dto.punishment;

import com.inferris.common.rest.domain.ActorSubject;

import java.util.Objects;
import java.util.UUID;

public final class PunishmentDto {
    private PunishmentDto() {
    }

    public record PunishmentResponse(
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

    public record CreatePunishmentRequest(
            UUID subjectActorId,
            UUID subjectPlayerId,
            UUID serverOriginId,
            String type,
            String reason,
            String note,
            Boolean isSilent,
            String endsAtMs
    ) {
        public static CreatePunishmentRequest forSubject(
                ActorSubject subject,
                UUID serverOriginId,
                String type,
                String reason,
                String note,
                Boolean isSilent,
                String endsAtMs
        ) {
            Objects.requireNonNull(subject, "subject");
            return new CreatePunishmentRequest(
                    subject.actorId().orElse(null),
                    subject.playerId().orElse(null),
                    serverOriginId,
                    type,
                    reason,
                    note,
                    isSilent,
                    endsAtMs
            );
        }
    }

    public record RevokePunishmentRequest(String reason) {
    }
}
