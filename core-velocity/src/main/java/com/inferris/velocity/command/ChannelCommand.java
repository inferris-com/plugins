package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.inferris.common.chat.ChatChannel;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.rest.generated.dto.UpdatePlayerRequest;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.StaffAuthorizationService;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

public class ChannelCommand implements SimpleCommand {
    private final Logger logger;
    private final PlayerService players;
    private final StaffAuthorizationService staffAuthorization;
    private final VelocityTaskExecutor executor;

    @Inject
    public ChannelCommand(
            Logger logger,
            PlayerService players,
            StaffAuthorizationService staffAuthorization,
            VelocityTaskExecutor executor
    ) {
        this.logger = logger;
        this.players = players;
        this.staffAuthorization = staffAuthorization;
        this.executor = executor;
    }

    @Override
    public void execute(Invocation invocation) {
        if (!(invocation.source() instanceof Player player)) {
            invocation.source().sendMessage(Component.text("Only players can run this command."));
            return;
        }

        String[] args = invocation.arguments();
        if (args.length != 2 || !"set".equalsIgnoreCase(args[0])) {
            player.sendMessage(Component.text("Usage: /channel set <global|staff>"));
            return;
        }

        ChatChannel.parse(args[1]).ifPresentOrElse(
                channel -> setChannel(player, channel),
                () -> player.sendMessage(Component.text("Usage: /channel set <global|staff>"))
        );
    }

    private void setChannel(Player velocityPlayer, ChatChannel channel) {
        players.getPlayerByMojangId(velocityPlayer.getUniqueId())
                .thenCompose(player -> {
                    if (channel != ChatChannel.STAFF) {
                        return updateChannel(player, channel);
                    }

                    return staffAuthorization.isStaffAuthorized(player)
                            .thenCompose(authorized -> {
                                if (!authorized) {
                                    velocityPlayer.sendMessage(Component.text("You cannot use the staff channel."));
                                    return java.util.concurrent.CompletableFuture.completedFuture(null);
                                }
                                return updateChannel(player, channel);
                            });
                })
                .thenAcceptAsync(updated -> {
                    if (updated != null) {
                        velocityPlayer.sendMessage(Component.text("Chat channel set to " + channel.key() + "."));
                    }
                }, executor)
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to update chat channel for {} to {}.",
                            velocityPlayer.getUsername(), channel.key(), exception);
                    velocityPlayer.sendMessage(Component.text("Failed to update chat channel."));
                    return null;
                }, executor);
    }

    private java.util.concurrent.CompletableFuture<InferrisPlayer> updateChannel(
            InferrisPlayer player,
            ChatChannel channel
    ) {
        return players.updatePlayer(
                player.id(),
                new UpdatePlayerRequest()
                        .username(player.username())
                        .flags(player.flags())
                        .orbs(player.orbs())
                        .chatChannel(UpdatePlayerRequest.ChatChannelEnum.fromValue(channel.key()))
        );
    }
}
