package com.inferris.common.domain.catalog;

public record Badge(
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
