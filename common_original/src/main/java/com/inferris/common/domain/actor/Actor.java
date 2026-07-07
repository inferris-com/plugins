package com.inferris.common.domain.actor;

import java.util.UUID;

public record Actor(
        UUID id,
        String name,
        String type,
        UUID playerId,
        String createdAtMs,
        String lastUpdatedAtMs
) {
}
