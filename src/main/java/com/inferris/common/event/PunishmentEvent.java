package com.inferris.common.event;

import com.inferris.common.domain.punishment.Punishment;

public record PunishmentEvent(String event, Punishment punishment) {
    public static final String CREATED = "punishment.created";
    public static final String REVOKED = "punishment.revoked";
    public static final String EXPIRED = "punishment.expired";

    public boolean isCreated() {
        return CREATED.equals(event);
    }

    public boolean isRevoked() {
        return REVOKED.equals(event);
    }

    public boolean isExpired() {
        return EXPIRED.equals(event);
    }
}
