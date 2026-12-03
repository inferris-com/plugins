package com.inferris.common.domain.server;

public record ServerStatus(ServerAvailability availability, String lastHeartbeatAtMs) {
    public static final ServerStatus UNKNOWN = new ServerStatus(ServerAvailability.UNKNOWN, null);
}
