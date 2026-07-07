package com.inferris.velocity.runtime;

import com.google.inject.Inject;
import com.inferris.common.event.PunishmentEvent;
import com.inferris.common.event.PunishmentEventService;
import com.inferris.common.domain.punishment.Punishment;
import com.inferris.common.redis.RedisEventBus;
import com.inferris.common.redis.RedisSubscription;
import com.inferris.common.service.PlayerService;
import com.inferris.velocity.punishment.PunishmentMessages;
import com.inferris.velocity.staff.VelocityStaffBroadcaster;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import org.slf4j.Logger;

public class VelocityPunishmentRuntime implements AutoCloseable {
    private final ProxyServer proxy;
    private final Logger logger;
    private final PunishmentEventService punishmentEvents;
    private final RedisEventBus eventBus;
    private final PlayerService players;
    private final VelocityStaffBroadcaster staffBroadcaster;
    private RedisSubscription subscription;

    @Inject
    public VelocityPunishmentRuntime(
            ProxyServer proxy,
            Logger logger,
            PunishmentEventService punishmentEvents,
            RedisEventBus eventBus,
            PlayerService players,
            VelocityStaffBroadcaster staffBroadcaster
    ) {
        this.proxy = proxy;
        this.logger = logger;
        this.punishmentEvents = punishmentEvents;
        this.eventBus = eventBus;
        this.players = players;
        this.staffBroadcaster = staffBroadcaster;
    }

    public void start() {
        if (subscription != null) {
            return;
        }
        subscription = punishmentEvents.subscribeAndCache(this::handlePunishmentEvent);
        logger.info("Subscribed to Inferris punishment events.");
    }

    private void handlePunishmentEvent(PunishmentEvent event) {
        Punishment punishment = event.punishment();
        if (punishment == null) {
            return;
        }

        if (event.isCreated() && punishment.isActive() && "ban".equalsIgnoreCase(punishment.type())) {
            disconnectOnlineSubject(punishment);
        }
        if (event.punishment() != null) {
            staffBroadcaster.broadcast(
                    PunishmentMessages.staffPunishmentNotice(event.punishment(), event.event()),
                    "punishment notice"
            );
        }
    }

    private void disconnectOnlineSubject(Punishment punishment) {
        for (Player onlinePlayer : proxy.getAllPlayers()) {
            players.getPlayerByMojangId(onlinePlayer.getUniqueId())
                    .thenAccept(player -> {
                        if (punishment.subjectActorId().equals(player.actorId())) {
                            onlinePlayer.disconnect(PunishmentMessages.banScreen(punishment));
                        }
                    })
                    .exceptionally(exception -> {
                        logger.warn("Failed to resolve Inferris player for online player {} during ban event.",
                                onlinePlayer.getUsername(), exception);
                        return null;
                    });
        }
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
