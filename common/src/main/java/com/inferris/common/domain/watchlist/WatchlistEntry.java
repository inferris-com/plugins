package com.inferris.common.domain.watchlist;

import java.util.UUID;

public record WatchlistEntry(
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
