package com.inferris.paper.staff;

import com.google.inject.Inject;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.StaffAuthorizationService;
import com.inferris.paper.runtime.PaperTaskExecutor;
import net.kyori.adventure.text.Component;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.slf4j.Logger;

public class PaperStaffBroadcaster {
    private final Server server;
    private final Logger logger;
    private final PlayerService players;
    private final StaffAuthorizationService staffAuthorization;
    private final PaperTaskExecutor executor;

    @Inject
    public PaperStaffBroadcaster(
            Server server,
            Logger logger,
            PlayerService players,
            StaffAuthorizationService staffAuthorization,
            PaperTaskExecutor executor
    ) {
        this.server = server;
        this.logger = logger;
        this.players = players;
        this.staffAuthorization = staffAuthorization;
        this.executor = executor;
    }

    public void broadcast(Component message, String description) {
        executor.execute(() -> {
            for (Player onlinePlayer : server.getOnlinePlayers()) {
                players.getPlayer(onlinePlayer.getUniqueId())
                        .thenCompose(staffAuthorization::isStaffAuthorized)
                        .thenAcceptAsync(authorized -> {
                            if (authorized) {
                                onlinePlayer.sendMessage(message);
                            }
                        }, executor)
                        .exceptionallyAsync(exception -> {
                            logger.warn("Failed to authorize {} recipient {}.",
                                    description, onlinePlayer.getName(), exception);
                            return null;
                        }, executor);
            }
        });
    }
}
