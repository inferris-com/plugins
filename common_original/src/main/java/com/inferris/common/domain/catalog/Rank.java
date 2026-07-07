package com.inferris.common.domain.catalog;

public record Rank(
        String key,
        String groupKey,
        String label,
        String description,
        String displayTag,
        String usernameColorHex,
        int tier,
        boolean isStaff,
        boolean isActive,
        String createdAtMs,
        String updatedAtMs
) {
}
