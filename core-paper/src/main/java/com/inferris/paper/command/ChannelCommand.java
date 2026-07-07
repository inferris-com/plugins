package com.inferris.paper.command;

import com.google.inject.Inject;
import com.inferris.common.chat.ChatChannel;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.rest.generated.dto.UpdatePlayerRequest;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.StaffAuthorizationService;
import com.inferris.paper.runtime.PaperTaskExecutor;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

public class ChannelCommand implements CommandExecutor {
    private final Logger logger;
    private final PlayerService players;
    private final StaffAuthorizationService staffAuthorization;
    private final PaperTaskExecutor executor;

    @Inject
    public ChannelCommand(
            Logger logger,
            PlayerService players,
            StaffAuthorizationService staffAuthorization,
            PaperTaskExecutor executor
    ) {
        this.logger = logger;
        this.players = players;
        this.staffAuthorization = staffAuthorization;
        this.executor = executor;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can run this command."));
            return true;
        }

        if (args.length != 2 || !"set".equalsIgnoreCase(args[0])) {
            player.sendMessage(Component.text("Usage: /channel set <global|staff>"));
            return true;
        }

        ChatChannel.parse(args[1]).ifPresentOrElse(
                channel -> setChannel(player, channel),
                () -> player.sendMessage(Component.text("Usage: /channel set <global|staff>"))
        );
        return true;
    }

    private void setChannel(Player paperPlayer, ChatChannel channel) {
        players.getPlayer(paperPlayer.getUniqueId())
                .thenCompose(player -> {
                    if (channel != ChatChannel.STAFF) {
                        return updateChannel(player, channel);
                    }

                    return staffAuthorization.isStaffAuthorized(player)
                            .thenCompose(authorized -> {
                                if (!authorized) {
                                    paperPlayer.sendMessage(Component.text("You cannot use the staff channel."));
                                    return java.util.concurrent.CompletableFuture.completedFuture(null);
                                }
                                return updateChannel(player, channel);
                            });
                })
                .thenAcceptAsync(updated -> {
                    if (updated != null) {
                        paperPlayer.sendMessage(Component.text("Chat channel set to " + channel.key() + "."));
                    }
                }, executor)
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to update chat channel for {} to {}.",
                            paperPlayer.getName(), channel.key(), exception);
                    paperPlayer.sendMessage(Component.text("Failed to update chat channel."));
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
