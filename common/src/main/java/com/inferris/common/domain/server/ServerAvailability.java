package com.inferris.common.domain.server;

/** API-reported availability, with heartbeat freshness taken into account. */
public enum ServerAvailability {
    ONLINE, OFFLINE, STALE, UNKNOWN;

    public static ServerAvailability fromSnapshot(String status, Boolean stale) {
        if ("offline".equals(status)) return OFFLINE;
        if (!"online".equals(status) || stale == null) return UNKNOWN;
        return stale ? STALE : ONLINE;
    }
}
