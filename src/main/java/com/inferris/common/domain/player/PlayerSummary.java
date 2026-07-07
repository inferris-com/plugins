package com.inferris.common.domain.player;

import java.util.UUID;

public record PlayerSummary(
        UUID id,
        UUID mojangId,
        UUID actorId,
        String username,
        String flags,
        String orbs,
        String chatChannel
) {
    public PlayerSummary(
            UUID id,
            String username,
            String flags,
            String orbs,
            String chatChannel
    ) {
        this(id, null, null, username, flags, orbs, chatChannel);
    }
}
