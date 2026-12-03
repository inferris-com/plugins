package com.inferris.common.domain.player;

import java.util.UUID;

public record VanishedPlayer(UUID id, UUID mojangId, UUID actorId, String username, String vanishedAtMs) {
}
