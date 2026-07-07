package com.inferris.common.service;

import java.util.List;

public record CacheBootstrapConfig(
        boolean catalogEnabled,
        boolean permissionsEnabled,
        boolean playerFlagsEnabled,
        boolean includeInactive,
        List<String> permissionKeys
) {
    public CacheBootstrapConfig {
        permissionKeys = List.copyOf(permissionKeys);
    }

    public static CacheBootstrapConfig defaults() {
        return new CacheBootstrapConfig(true, true, true, false, List.of());
    }
}
