package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.StaffAuthorizationService;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.inferris.velocity.staff.VelocityStaffBroadcaster;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

import java.util.Arrays;

public class StaffChatCommand implements SimpleCommand {
    private final Logger logger;
    private final PlayerService players;
    private final StaffAuthorizationService staffAuthorization;
    private final VelocityStaffBroadcaster staffBroadcaster;
    private final VelocityTaskExecutor executor;

    @Inject
    public StaffChatCommand(
            Logger logger,
            PlayerService players,
            StaffAuthorizationService staffAuthorization,
            VelocityStaffBroadcaster staffBroadcaster,
            VelocityTaskExecutor executor
    ) {
        this.logger = logger;
        this.players = players;
        this.staffAuthorization = staffAuthorization;
        this.staffBroadcaster = staffBroadcaster;
        this.executor = executor;
    }

    @Override
    public void execute(Invocation invocation) {
        if (!(invocation.source() instanceof Player player)) {
            invocation.source().sendMessage(Component.text("Only players can run this command."));
            return;
        }

        if (invocation.arguments().length == 0) {
            player.sendMessage(Component.text("Usage: /staffchat <message>"));
            return;
        }

        String message = String.join(" ", Arrays.asList(invocation.arguments()));
        players.getPlayerByMojangId(player.getUniqueId())
                .thenCompose(sender -> staffAuthorization.isStaffAuthorized(sender)
                        .thenApply(authorized -> new StaffChatRequest(sender, authorized)))
                .thenAcceptAsync(request -> {
                    if (!request.authorized()) {
                        player.sendMessage(Component.text("You cannot use staff chat."));
                        return;
                    }

                    broadcast(request.sender(), message);
                }, executor)
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to send staff chat for {}.", player.getUsername(), exception);
                    player.sendMessage(Component.text("Failed to send staff chat."));
                    return null;
                }, executor);
    }

    private void broadcast(InferrisPlayer sender, String message) {
        Component formatted = Component.text("[Staff] " + sender.username() + ": " + message);
        staffBroadcaster.broadcast(formatted, "staff chat");
    }

    private record StaffChatRequest(InferrisPlayer sender, boolean authorized) {
    }
}
