package com.inferris.common.event;

import com.inferris.common.redis.RedisChannels;
import com.inferris.common.redis.RedisEventBus;
import com.inferris.common.redis.RedisEventHandler;
import com.inferris.common.redis.RedisSubscription;

import java.util.Objects;

public class PunishmentEventClient {
    private final RedisEventBus eventBus;

    public PunishmentEventClient(RedisEventBus eventBus) {
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus");
    }

    public RedisSubscription subscribe(RedisEventHandler<PunishmentEvent> handler) {
        return eventBus.subscribe(RedisChannels.PUNISHMENT_EVENTS, PunishmentEvent.class, handler);
    }

    public void publish(PunishmentEvent event) {
        eventBus.publish(RedisChannels.PUNISHMENT_EVENTS, event);
    }
}
