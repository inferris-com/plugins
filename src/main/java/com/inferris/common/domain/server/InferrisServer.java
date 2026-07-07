package com.inferris.common.domain.server;

import java.util.UUID;

public record InferrisServer(
        UUID id,
        String name,
        String type,
        String environment,
        String status,
        Integer port,
        String version,
        String lastStartedAtMs,
        String lastHeartbeatAtMs,
        String createdAtMs,
        String lastUpdatedAtMs
) {
}
