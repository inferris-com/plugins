package com.inferris.common.event;

import com.inferris.common.redis.RedisEventHandler;
import com.inferris.common.redis.RedisSubscription;
import com.inferris.common.service.PunishmentService;

import java.util.Objects;

public class PunishmentEventService {
    private final PunishmentEventClient client;
    private final PunishmentService punishments;

    public PunishmentEventService(PunishmentEventClient client, PunishmentService punishments) {
        this.client = Objects.requireNonNull(client, "client");
        this.punishments = Objects.requireNonNull(punishments, "punishments");
    }

    public RedisSubscription subscribeAndCache(RedisEventHandler<PunishmentEvent> handler) {
        Objects.requireNonNull(handler, "handler");

        return client.subscribe(event -> {
            if (event.punishment() != null) {
                punishments.applyEvent(event.punishment(), event.isRevoked() || event.isExpired());
            }

            handler.handle(event);
        });
    }

    public RedisSubscription subscribeAndCache() {
        return subscribeAndCache(_event -> {
        });
    }
}
