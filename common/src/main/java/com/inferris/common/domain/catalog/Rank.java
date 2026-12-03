package com.inferris.common.domain.catalog;

import java.util.List;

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
        String updatedAtMs,
        List<RankTagSegment> tagSegments
) {
    public Rank {
        tagSegments = tagSegments == null ? List.of() : List.copyOf(tagSegments);
    }

    public Rank(String key, String groupKey, String label, String description, String displayTag,
                String usernameColorHex, int tier, boolean isStaff, boolean isActive,
                String createdAtMs, String updatedAtMs) {
        this(key, groupKey, label, description, displayTag, usernameColorHex, tier, isStaff,
                isActive, createdAtMs, updatedAtMs, List.of());
    }
}
