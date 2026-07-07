package com.inferris.paper.runtime;

import com.google.inject.Inject;
import com.inferris.common.event.PunishmentEventService;
import com.inferris.common.redis.RedisEventBus;
import com.inferris.common.redis.RedisSubscription;
import org.slf4j.Logger;

public class PaperPunishmentRuntime implements AutoCloseable {
    private final Logger logger;
    private final PunishmentEventService punishmentEvents;
    private final RedisEventBus eventBus;
    private RedisSubscription subscription;

    @Inject
    public PaperPunishmentRuntime(
            Logger logger,
            PunishmentEventService punishmentEvents,
            RedisEventBus eventBus
    ) {
        this.logger = logger;
        this.punishmentEvents = punishmentEvents;
        this.eventBus = eventBus;
    }

    public void start() {
        if (subscription != null) {
            return;
        }
        subscription = punishmentEvents.subscribeAndCache();
        logger.info("Subscribed to Inferris punishment events.");
    }

    @Override
    public void close() {
        if (subscription != null) {
            subscription.close();
            subscription = null;
        }
        eventBus.close();
    }
}
