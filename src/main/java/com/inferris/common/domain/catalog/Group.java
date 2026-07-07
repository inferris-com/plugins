package com.inferris.common.domain.catalog;

public record Group(
        String key,
        String label,
        int priority,
        boolean isStaff,
        String createdAtMs,
        String updatedAtMs
) {
}
