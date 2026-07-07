package com.inferris.common.event;

import com.inferris.common.redis.RedisEventHandler;
import com.inferris.common.redis.RedisSubscription;

import java.util.Objects;

public class ReportEventService {
    private final ReportEventClient client;

    public ReportEventService(ReportEventClient client) {
        this.client = Objects.requireNonNull(client, "client");
    }

    public RedisSubscription subscribe(RedisEventHandler<ReportEvent> handler) {
        return client.subscribe(handler);
    }
}
