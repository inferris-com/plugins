package com.inferris.common.domain.server;

import java.util.UUID;

public record ServerAccessPolicy(
        UUID id,
        String mode,
        UUID requiredPermissionId,
        String requiredRankKey,
        String note,
        String createdAtMs,
        String updatedAtMs
) {
}
