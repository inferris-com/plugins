package com.inferris.common.service;

public record CacheWarmupItem(String name, int entries, String detail) {
    public CacheWarmupItem {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name cannot be blank");
        }
        if (entries < 0) {
            throw new IllegalArgumentException("entries cannot be negative");
        }
        detail = detail == null ? "" : detail;
    }
}
