package com.inferris.common.domain.player;

import java.util.List;
import java.util.UUID;

public record InferrisPlayer(
        UUID id,
        UUID mojangId,
        UUID actorId,
        String username,
        String flags,
        String orbs,
        String chatChannel,
        EmbeddedPlayerProfile profile,
        List<Integer> badges,
        List<PlayerRankSummary> rankAssignments,
        String createdAtMs,
        String lastSeenAtMs,
        UUID lastServerId
) {
    public InferrisPlayer {
        badges = badges == null ? List.of() : List.copyOf(badges);
        rankAssignments = rankAssignments == null ? List.of() : List.copyOf(rankAssignments);
    }

    public InferrisPlayer(
            UUID id,
            String username,
            String flags,
            String orbs,
            String chatChannel,
            EmbeddedPlayerProfile profile,
            List<Integer> badges,
            List<PlayerRankSummary> rankAssignments,
            String createdAtMs,
            String lastSeenAtMs,
            UUID lastServerId
    ) {
        this(
                id,
                null,
                null,
                username,
                flags,
                orbs,
                chatChannel,
                profile,
                badges,
                rankAssignments,
                createdAtMs,
                lastSeenAtMs,
                lastServerId
        );
    }
}
