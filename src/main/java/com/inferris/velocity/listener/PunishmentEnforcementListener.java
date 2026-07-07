package com.inferris.velocity.listener;

import com.google.inject.Inject;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.PunishmentService;
import com.inferris.velocity.punishment.PunishmentMessages;
import com.velocitypowered.api.event.EventTask;
import com.velocitypowered.api.event.ResultedEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.proxy.Player;
import org.slf4j.Logger;

import java.util.concurrent.CompletableFuture;

public class PunishmentEnforcementListener {
    private final Logger logger;
    private final PlayerService players;
    private final PunishmentService punishments;

    @Inject
    public PunishmentEnforcementListener(
            Logger logger,
            PlayerService players,
            PunishmentService punishments
    ) {
        this.logger = logger;
        this.players = players;
        this.punishments = punishments;
    }

    @Subscribe
    public EventTask onLogin(LoginEvent event) {
        Player player = event.getPlayer();
        CompletableFuture<Void> check = players.getPlayerByMojangId(player.getUniqueId())
                .thenCompose(profile -> punishments.getActiveBan(profile.actorId()))
                .thenAccept(activeBan -> activeBan.ifPresent(ban ->
                        event.setResult(ResultedEvent.ComponentResult.denied(PunishmentMessages.banScreen(ban)))
                ))
                .exceptionally(exception -> {
                    logger.warn("Failed to verify active ban for {}. Allowing login.", player.getUsername(), exception);
                    return null;
                });

        return EventTask.resumeWhenComplete(check);
    }
}
