package com.inferris.common.domain.player;

import com.google.gson.JsonElement;

public record EmbeddedPlayerProfile(
        String bio,
        String pronouns,
        Integer featuredBadgeId,
        String locale,
        JsonElement preferences
) {
}
