package com.inferris.common.domain.server;

import java.util.UUID;

public record InferrisServer(
        UUID id,
        String name,
        String type,
        String environment,
        Integer port,
        String createdAtMs,
        String lastUpdatedAtMs
) {
}
