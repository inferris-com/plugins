package com.inferris.common.domain.server;

import java.util.UUID;

public record ServerLockdown(
        UUID id,
        String scope,
        UUID serverId,
        String requiredRankKey,
        String reason,
        UUID issuedByActorId,
        boolean isActive,
        String startedAtMs,
        String endsAtMs
) {
}
