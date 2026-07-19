package com.inferris.common.rest.dto.server;

import java.util.Map;
import java.util.Objects;

public record ServerInstanceEventRequest(
        String eventId,
        int sequence,
        String occurredAtMs,
        String type,
        Map<String, ?> payload
) {
    public ServerInstanceEventRequest {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAtMs, "occurredAtMs");
        Objects.requireNonNull(type, "type");
        payload = payload == null ? Map.of() : Map.copyOf(payload);
    }
}
