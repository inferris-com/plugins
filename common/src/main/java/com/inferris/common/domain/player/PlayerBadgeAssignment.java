package com.inferris.common.domain.player;

import java.util.UUID;

public record PlayerBadgeAssignment(UUID playerId, int badgeId, String earnedAtMs, String source) {
}
