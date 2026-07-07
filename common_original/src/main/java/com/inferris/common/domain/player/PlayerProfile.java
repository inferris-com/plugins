package com.inferris.common.domain.player;

import com.google.gson.JsonElement;

import java.util.UUID;

public record PlayerProfile(
        UUID playerId,
        String bio,
        String pronouns,
        Integer featuredBadgeId,
        String locale,
        JsonElement preferences
) {
}
