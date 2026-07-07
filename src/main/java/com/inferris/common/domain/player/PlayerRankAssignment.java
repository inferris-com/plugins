package com.inferris.common.domain.player;

import java.util.UUID;

public record PlayerRankAssignment(
        UUID playerId,
        String groupKey,
        String rankKey,
        String assignedAtMs,
        UUID assignedByActorId,
        String source
) {
}
