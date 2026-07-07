package com.inferris.common.rest.dto.watchlist;

import com.inferris.common.rest.domain.ActorSubject;

import java.util.Objects;
import java.util.UUID;

public final class WatchlistDto {
    private WatchlistDto() {
    }

    public record WatchlistEntryResponse(
            int id,
            UUID subjectActorId,
            UUID subjectPlayerId,
            String subjectUsername,
            UUID addedByActorId,
            String reason,
            String severity,
            boolean alertOnJoin,
            boolean alertOnChat,
            String alertNote,
            String expiresAtMs,
            UUID clearedByActorId,
            String clearedAtMs,
            String addedAtMs,
            String updatedAtMs
    ) {
    }

    public record AddWatchlistEntryRequest(
            UUID subjectActorId,
            UUID subjectPlayerId,
            String reason,
            String severity,
            Boolean alertOnJoin,
            Boolean alertOnChat,
            String alertNote,
            String expiresAtMs
    ) {
        public static AddWatchlistEntryRequest forSubject(
                ActorSubject subject,
                String reason,
                String severity,
                Boolean alertOnJoin,
                Boolean alertOnChat,
                String alertNote,
                String expiresAtMs
        ) {
            Objects.requireNonNull(subject, "subject");
            return new AddWatchlistEntryRequest(
                    subject.actorId().orElse(null),
                    subject.playerId().orElse(null),
                    reason,
                    severity,
                    alertOnJoin,
                    alertOnChat,
                    alertNote,
                    expiresAtMs
            );
        }
    }

    public record ClearWatchlistEntryRequest(
            UUID subjectActorId,
            UUID subjectPlayerId,
            String reason
    ) {
        public static ClearWatchlistEntryRequest forSubject(ActorSubject subject, String reason) {
            Objects.requireNonNull(subject, "subject");
            return new ClearWatchlistEntryRequest(
                    subject.actorId().orElse(null),
                    subject.playerId().orElse(null),
                    reason
            );
        }
    }
}
