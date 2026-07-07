package com.inferris.common.event;

import com.inferris.common.redis.RedisEventBus;

import java.util.Objects;

public class InferrisEventClients {
    private final RedisEventBus eventBus;
    private final PunishmentEventClient punishments;
    private final ReportEventClient reports;

    public InferrisEventClients(RedisEventBus eventBus, PunishmentEventClient punishments, ReportEventClient reports) {
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus");
        this.punishments = Objects.requireNonNull(punishments, "punishments");
        this.reports = Objects.requireNonNull(reports, "reports");
    }

    public static InferrisEventClients create(RedisEventBus eventBus) {
        Objects.requireNonNull(eventBus, "eventBus");
        return new InferrisEventClients(
                eventBus,
                new PunishmentEventClient(eventBus),
                new ReportEventClient(eventBus)
        );
    }

    public RedisEventBus eventBus() {
        return eventBus;
    }

    public PunishmentEventClient punishments() {
        return punishments;
    }

    public ReportEventClient reports() {
        return reports;
    }
}
