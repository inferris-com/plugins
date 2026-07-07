package com.inferris.common.event;

import com.inferris.common.redis.RedisChannels;
import com.inferris.common.redis.RedisEventBus;
import com.inferris.common.redis.RedisEventHandler;
import com.inferris.common.redis.RedisSubscription;

import java.util.Objects;

public class ReportEventClient {
    private final RedisEventBus eventBus;

    public ReportEventClient(RedisEventBus eventBus) {
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus");
    }

    public RedisSubscription subscribe(RedisEventHandler<ReportEvent> handler) {
        return eventBus.subscribe(RedisChannels.REPORT_EVENTS, ReportEvent.class, handler);
    }

    public void publish(ReportEvent event) {
        eventBus.publish(RedisChannels.REPORT_EVENTS, event);
    }
}
