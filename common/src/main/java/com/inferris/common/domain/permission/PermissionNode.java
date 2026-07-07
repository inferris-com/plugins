package com.inferris.common.domain.permission;

import java.util.UUID;

public record PermissionNode(
        UUID id,
        String key,
        String category,
        String description,
        boolean isActive,
        String createdAtMs,
        String updatedAtMs
) {
}
