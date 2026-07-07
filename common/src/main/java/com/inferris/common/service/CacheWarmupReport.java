package com.inferris.common.service;

import java.time.Duration;
import java.util.List;

public record CacheWarmupReport(List<CacheWarmupItem> items, Duration duration) {
    public CacheWarmupReport {
        items = List.copyOf(items);
        if (duration == null) {
            throw new IllegalArgumentException("duration cannot be null");
        }
    }

    public int totalEntries() {
        return items.stream().mapToInt(CacheWarmupItem::entries).sum();
    }
}
