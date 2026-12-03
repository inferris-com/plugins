package com.inferris.common.domain.player;

public record PlayerFlagDefinition(
        String key,
        int bitPosition,
        String bitValue,
        String label,
        String description,
        boolean isActive,
        String source
) {
}
