package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.inferris.common.domain.catalog.Group;
import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.rest.generated.dto.AssignPlayerBadgeRequest;
import com.inferris.common.rest.generated.dto.ReplacePlayerRankAssignmentRequest;
import com.inferris.common.service.CatalogService;
import com.inferris.common.service.PlayerResolver;
import com.inferris.common.service.PlayerService;
import com.inferris.velocity.config.InferrisVelocityConfig;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class PlayerToolsCommand implements SimpleCommand {
    private final Logger logger;
    private final ProxyServer proxy;
    private final InferrisVelocityConfig config;
    private final VelocityCommandAccess access;
    private final PlayerService players;
    private final CatalogService catalog;
    private final VelocityTaskExecutor executor;

    @Inject
    public PlayerToolsCommand(
            Logger logger,
            ProxyServer proxy,
            InferrisVelocityConfig config,
            VelocityCommandAccess access,
            PlayerService players,
            CatalogService catalog,
            VelocityTaskExecutor executor
    ) {
        this.logger = logger;
        this.proxy = proxy;
        this.config = config;
        this.access = access;
        this.players = players;
        this.catalog = catalog;
        this.executor = executor;
    }

    @Override
    public void execute(Invocation invocation) {
        switch (invocation.alias().toLowerCase()) {
            case "rank" -> rank(invocation);
            case "badge" -> badge(invocation);
            case "inferris" -> inferris(invocation);
            default -> invocation.source().sendMessage(Component.text("Unknown player tool command."));
        }
    }

    @Override
    public List<String> suggest(Invocation invocation) {
        if (!"rank".equalsIgnoreCase(invocation.alias())) {
            return List.of();
        }
        String[] args = invocation.arguments();
        if (args.length == 0 || args.length == 1) {
            String prefix = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
            return List.of("set", "remove").stream().filter(action -> action.startsWith(prefix)).toList();
        }
        return List.of();
    }

    private void rank(Invocation invocation) {
        String[] args = invocation.arguments();
        if (args.length != 4 || (!"set".equalsIgnoreCase(args[0]) && !"remove".equalsIgnoreCase(args[0]))) {
            invocation.source().sendMessage(Component.text("Usage: /rank <set|remove> <player> <group> <rank>"));
            return;
        }
        boolean remove = "remove".equalsIgnoreCase(args[0]);
        access.require(invocation.source(), "players.rank.set")
                .thenCompose(authorized -> {
                    if (authorized == null) return CompletableFuture.<String>completedFuture(null);
                    return resolvePlayerId(args[1]).thenCompose(playerId -> remove
                            ? players.deleteRank(authorized.credential(), playerId, args[2], args[3])
                                    .thenApply(_ignored -> "Removed rank " + args[2] + "=" + args[3] + ".")
                            : players.replaceRank(authorized.credential(), playerId, args[2], args[3],
                                    new ReplacePlayerRankAssignmentRequest().source("velocity-command"))
                                    .thenApply(result -> "Set rank " + result.groupKey() + "=" + result.rankKey() + "."));
                })
                .thenAcceptAsync(message -> {
                    if (message != null) invocation.source().sendMessage(Component.text(message));
                }, executor)
                .exceptionallyAsync(exception -> {
                    String action = remove ? "remove" : "set";
                    logger.warn("Failed to {} rank.", action, exception);
                    invocation.source().sendMessage(Component.text("Failed to " + action + " rank: " + rootMessage(exception)));
                    return null;
                }, executor);
    }

    private void badge(Invocation invocation) {
        String[] args = invocation.arguments();
        if (args.length != 3 || (!"award".equals(args[0]) && !"revoke".equals(args[0]))) {
            invocation.source().sendMessage(Component.text("Usage: /badge award <player> <badgeId> | /badge revoke <player> <badgeId>"));
            return;
        }
        String permission = "award".equals(args[0]) ? "players.badge.award" : "players.badge.revoke";
        access.require(invocation.source(), permission)
                .thenCompose(authorized -> {
                    if (authorized == null) return CompletableFuture.completedFuture(null);
                    return resolvePlayerId(args[1]).thenCompose(playerId -> {
                        int badgeId = Integer.parseInt(args[2]);
                        return "award".equals(args[0])
                                ? players.createBadge(playerId, new AssignPlayerBadgeRequest().badgeId(badgeId).source("velocity-command")).thenApply(_badge -> "Awarded badge " + badgeId + ".")
                                : players.deleteBadge(playerId, badgeId).thenApply(_ignored -> "Revoked badge " + badgeId + ".");
                    });
                })
                .thenAcceptAsync(message -> {
                    if (message != null) invocation.source().sendMessage(Component.text(message));
                }, executor)
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to update badge.", exception);
                    invocation.source().sendMessage(Component.text("Failed to update badge: " + rootMessage(exception)));
                    return null;
                }, executor);
    }

    private void inferris(Invocation invocation) {
        String[] args = invocation.arguments();
        if (args.length != 1) {
            invocation.source().sendMessage(Component.text("Usage: /inferris groups|ranks|badges|server"));
            return;
        }
        access.require(invocation.source(), "catalog.read")
                .thenCompose(authorized -> {
                    if (authorized == null) return CompletableFuture.completedFuture(null);
                    return switch (args[0]) {
                        case "groups" -> catalog.listGroups(false).thenApply(groups -> groups.stream().map(Group::key).collect(Collectors.joining(", ")));
                        case "ranks" -> catalog.listAllRanks().thenApply(ranks -> ranks.stream().map(Rank::key).collect(Collectors.joining(", ")));
                        case "badges" -> catalog.listBadges(true).thenApply(badges -> badges.stream().map(b -> b.id() + ":" + b.key()).collect(Collectors.joining(", ")));
                        case "server" -> CompletableFuture.completedFuture("name=" + config.serverName() + " id=" + value(config.serverId()));
                        default -> CompletableFuture.completedFuture("Unknown catalog command.");
                    };
                })
                .thenAcceptAsync(message -> {
                    if (message != null) invocation.source().sendMessage(Component.text(message));
                }, executor);
    }

    private CompletableFuture<UUID> resolvePlayerId(String target) {
        return PlayerResolver.resolvePlayerId(
                players,
                playerName -> proxy.getPlayer(playerName).map(com.velocitypowered.api.proxy.Player::getUniqueId),
                target
        );
    }

    private static String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) current = current.getCause();
        return current.getMessage();
    }

    private static String value(Object value) {
        return value == null ? "-" : value.toString();
    }
}
