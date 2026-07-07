package com.inferris.common.rest.dto.permission;

import java.util.UUID;

public final class PermissionDto {
    private PermissionDto() {
    }

    public record PermissionNodeResponse(
            UUID id,
            String key,
            String category,
            String description,
            boolean isActive,
            String createdAtMs,
            String updatedAtMs
    ) {
    }

    public record PermissionRuleResponse(
            UUID permissionId,
            String permissionKey,
            String rankKey,
            String effect,
            String createdAtMs,
            String updatedAtMs
    ) {
    }

    public record CreatePermissionNodeRequest(
            String key,
            String description,
            String category,
            boolean isActive
    ) {
    }

    public record ReplacePermissionRuleRequest(String effect) {
    }
}
