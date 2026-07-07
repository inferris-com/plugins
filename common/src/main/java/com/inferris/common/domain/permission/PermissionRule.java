package com.inferris.common.domain.permission;

import java.util.UUID;

public record PermissionRule(
        UUID permissionId,
        String permissionKey,
        String rankKey,
        String effect,
        String createdAtMs,
        String updatedAtMs
) {
}
