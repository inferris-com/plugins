package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.inferris.common.domain.catalog.Badge;
import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.service.CatalogService;
import com.inferris.common.service.PlayerResolver;
import com.inferris.common.service.PlayerService;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ProfileCommand implements SimpleCommand {
    private final Logger logger;
    private final ProxyServer proxy;
    private final VelocityCommandAccess access;
    private final PlayerService players;
    private final CatalogService catalog;
    private final VelocityTaskExecutor executor;

    @Inject
    public ProfileCommand(
            Logger logger,
            ProxyServer proxy,
            VelocityCommandAccess access,
            PlayerService players,
            CatalogService catalog,
            VelocityTaskExecutor executor
    ) {
        this.logger = logger;
        this.proxy = proxy;
        this.access = access;
        this.players = players;
        this.catalog = catalog;
        this.executor = executor;
    }

    @Override
    public void execute(Invocation invocation) {
        String[] args = invocation.arguments();
        if (args.length > 1) {
            invocation.source().sendMessage(Component.text("Usage: /profile [player]", CommandStyle.WARN));
            return;
        }
        String target = args.length == 0 ? null : args[0];
        access.require(invocation.source(), "players.profile.read")
                .thenCompose(authorized -> {
                    if (authorized == null) {
                        return CompletableFuture.completedFuture(null);
                    }
                    CompletableFuture<UUID> playerId = target == null
                            ? CompletableFuture.completedFuture(authorized.profile().id())
                            : resolvePlayerId(target);
                    return playerId.thenCompose(players::getPlayer);
                })
                .thenCompose(player -> {
                    if (player == null) {
                        return CompletableFuture.completedFuture(null);
                    }
                    CompletableFuture<List<Badge>> badges = catalog.listBadges(true);
                    CompletableFuture<List<Rank>> ranks = catalog.listAllRanks();
                    return CompletableFuture.allOf(badges, ranks)
                            .thenApply(_ignored -> new ProfileView(player, badges.join(), ranks.join()));
                })
                .thenAcceptAsync(view -> {
                    if (view != null) {
                        invocation.source().sendMessage(CommandStyle.lines(ProfileRenderer.publicProfileLines(
                                view.player(),
                                view.badges(),
                                view.ranks()
                        )));
                    }
                }, executor)
                .exceptionallyAsync(exception -> fail(invocation, exception), executor);
    }

    private CompletableFuture<UUID> resolvePlayerId(String target) {
        return PlayerResolver.resolvePlayerId(
                players,
                playerName -> proxy.getPlayer(playerName).map(com.velocitypowered.api.proxy.Player::getUniqueId),
                target
        );
    }

    private Void fail(Invocation invocation, Throwable exception) {
        logger.warn("Failed to show profile.", exception);
        invocation.source().sendMessage(CommandStyle.error("show profile", exception));
        return null;
    }

    private record ProfileView(InferrisPlayer player, List<Badge> badges, List<Rank> ranks) {
    }
}
