package com.inferris.common.rest.dto.catalog;

public final class CatalogDto {
    private CatalogDto() {
    }

    public record GroupResponse(
            String key,
            String label,
            int priority,
            boolean isStaff,
            String createdAtMs,
            String updatedAtMs
    ) {
    }

    public record RankResponse(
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

    public record BadgeResponse(
            int id,
            String key,
            String label,
            String description,
            String color,
            String emoji,
            int displayOrder,
            boolean isActive
    ) {
    }
}
