package com.inferris.paper.command;

import com.google.inject.Inject;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.CatalogService;
import com.inferris.common.service.EffectiveRanks;
import com.inferris.paper.chat.RankPresentation;
import com.inferris.common.service.StaffAuthorizationService;
import com.inferris.paper.runtime.PaperTaskExecutor;
import com.inferris.paper.staff.PaperStaffBroadcaster;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class StaffChatCommand implements CommandExecutor {
    private final Logger logger;
    private final PlayerService players;
    private final CatalogService catalog;
    private final StaffAuthorizationService staffAuthorization;
    private final PaperStaffBroadcaster staffBroadcaster;
    private final PaperTaskExecutor executor;

    @Inject
    public StaffChatCommand(
            Logger logger,
            PlayerService players,
            CatalogService catalog,
            StaffAuthorizationService staffAuthorization,
            PaperStaffBroadcaster staffBroadcaster,
            PaperTaskExecutor executor
    ) {
        this.logger = logger;
        this.players = players;
        this.catalog = catalog;
        this.staffAuthorization = staffAuthorization;
        this.staffBroadcaster = staffBroadcaster;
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

        if (args.length == 0) {
            player.sendMessage(Component.text("Usage: /staffchat <message>"));
            return true;
        }

        String message = String.join(" ", Arrays.asList(args));
        players.getPlayerByMojangId(player.getUniqueId())
                .thenCompose(senderProfile -> staffAuthorization.isStaffAuthorized(senderProfile)
                        .thenCompose(authorized -> {
                            if (!authorized) return CompletableFuture.completedFuture(new StaffChatRequest(senderProfile, false, new EffectiveRanks(List.of())));
                            return catalog.effectiveRanks(senderProfile)
                                    .exceptionally(error -> {
                                        logger.debug("Could not resolve staff chat rank for {}.", senderProfile.username(), error);
                                        return new EffectiveRanks(List.of());
                                    })
                                    .thenApply(ranks -> new StaffChatRequest(senderProfile, true, ranks));
                        }))
                .thenAcceptAsync(request -> {
                    if (!request.authorized()) {
                        player.sendMessage(Component.text("You cannot use staff chat."));
                        return;
                    }

                    broadcast(request.sender(), request.ranks(), message);
                }, executor)
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to send staff chat for {}.", player.getName(), exception);
                    player.sendMessage(Component.text("Failed to send staff chat."));
                    return null;
                }, executor);

        return true;
    }

    private void broadcast(InferrisPlayer sender, EffectiveRanks ranks, String message) {
        staffBroadcaster.broadcast(Component.text("[Staff] ")
                .append(RankPresentation.chat(RankPresentation.name(sender.username(), ranks), Component.text(message))), "staff chat");
    }

    private record StaffChatRequest(InferrisPlayer sender, boolean authorized, EffectiveRanks ranks) {
    }
}
