package com.inferris.common.service;

import java.time.Duration;

public record CacheSettings(
        Duration actorTtl,
        Duration catalogTtl,
        Duration playerTtl,
        Duration permissionTtl,
        Duration serverTtl,
        Duration punishmentTtl
) {
    public static CacheSettings defaults() {
        return new CacheSettings(
                Duration.ofMinutes(5),
                Duration.ofMinutes(10),
                Duration.ofMinutes(2),
                Duration.ofMinutes(5),
                Duration.ofMinutes(1),
                Duration.ofSeconds(30)
        );
    }
}
