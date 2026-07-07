package com.inferris.velocity.staff;

import com.google.inject.Inject;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.StaffAuthorizationService;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

public class VelocityStaffBroadcaster {
    private final ProxyServer proxy;
    private final Logger logger;
    private final PlayerService players;
    private final StaffAuthorizationService staffAuthorization;
    private final VelocityTaskExecutor executor;

    @Inject
    public VelocityStaffBroadcaster(
            ProxyServer proxy,
            Logger logger,
            PlayerService players,
            StaffAuthorizationService staffAuthorization,
            VelocityTaskExecutor executor
    ) {
        this.proxy = proxy;
        this.logger = logger;
        this.players = players;
        this.staffAuthorization = staffAuthorization;
        this.executor = executor;
    }

    public void broadcast(Component message, String description) {
        for (Player onlinePlayer : proxy.getAllPlayers()) {
            players.getPlayerByMojangId(onlinePlayer.getUniqueId())
                    .thenCompose(staffAuthorization::isStaffAuthorized)
                    .thenAcceptAsync(authorized -> {
                        if (authorized) {
                            onlinePlayer.sendMessage(message);
                        }
                    }, executor)
                    .exceptionallyAsync(exception -> {
                        logger.warn("Failed to authorize {} recipient {}.",
                                description, onlinePlayer.getUsername(), exception);
                        return null;
                    }, executor);
        }
    }
}
