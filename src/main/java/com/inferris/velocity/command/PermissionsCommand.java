package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.inferris.common.domain.permission.PermissionNode;
import com.inferris.common.domain.permission.PermissionRule;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerRankSummary;
import com.inferris.common.service.PermissionService;
import com.inferris.common.service.PlayerResolver;
import com.inferris.common.service.PlayerService;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class PermissionsCommand implements SimpleCommand {
    private final Logger logger;
    private final ProxyServer proxy;
    private final VelocityCommandAccess access;
    private final PlayerService players;
    private final PermissionService permissions;
    private final VelocityTaskExecutor executor;

    @Inject
    public PermissionsCommand(
            Logger logger,
            ProxyServer proxy,
            VelocityCommandAccess access,
            PlayerService players,
            PermissionService permissions,
            VelocityTaskExecutor executor
    ) {
        this.logger = logger;
        this.proxy = proxy;
        this.access = access;
        this.players = players;
        this.permissions = permissions;
        this.executor = executor;
    }

    @Override
    public void execute(Invocation invocation) {
        String[] args = invocation.arguments();
        if (args.length > 1) {
            invocation.source().sendMessage(Component.text("Usage: /permissions [player]", CommandStyle.WARN));
            return;
        }
        String target = args.length == 0 ? null : args[0];
        access.require(invocation.source(), target == null ? "players.profile.read" : "players.lookup.staff")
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
                    return permissions.listPermissions(false, null).thenCompose(nodes -> {
                        List<CompletableFuture<List<PermissionRule>>> ruleFutures = nodes.stream()
                                .map(node -> permissions.listRules(node.key()))
                                .toList();
                        return CompletableFuture.allOf(ruleFutures.toArray(CompletableFuture[]::new))
                                .thenApply(_ignored -> new PermissionView(
                                        player,
                                        nodes,
                                        ruleFutures.stream().flatMap(future -> future.join().stream()).toList()
                                ));
                    });
                })
                .thenAcceptAsync(view -> {
                    if (view != null) {
                        invocation.source().sendMessage(render(view));
                    }
                }, executor)
                .exceptionallyAsync(exception -> fail(invocation, exception), executor);
    }

    private Component render(PermissionView view) {
        List<Component> lines = new ArrayList<>();
        lines.add(CommandStyle.header("Permissions " + view.player().username()));
        lines.add(CommandStyle.line("Ranks", ProfileRenderer.rankSummary(view.player(), List.of())));
        for (PlayerRankSummary rank : view.player().rankAssignments().stream()
                .sorted(Comparator.comparing(PlayerRankSummary::groupKey).thenComparing(PlayerRankSummary::rankKey))
                .toList()) {
            List<PermissionRule> rankRules = view.rules().stream()
                    .filter(rule -> rank.rankKey().equals(rule.rankKey()))
                    .sorted(Comparator.comparing(PermissionRule::permissionKey))
                    .toList();
            if (rankRules.isEmpty()) {
                continue;
            }
            lines.add(Component.text(rank.groupKey() + "=" + rank.rankKey(), CommandStyle.PRIMARY));
            for (PermissionRule rule : rankRules) {
                PermissionNode node = view.nodes().stream()
                        .filter(candidate -> candidate.key().equals(rule.permissionKey()))
                        .findFirst()
                        .orElse(null);
                lines.add(CommandStyle.bullet(Component.text()
                        .append(effect(rule.effect()))
                        .append(Component.text(" "))
                        .append(Component.text(rule.permissionKey(), "allow".equals(rule.effect()) ? CommandStyle.GOOD : CommandStyle.BAD))
                        .append(Component.text(node == null || node.description() == null ? "" : " - " + node.description(), CommandStyle.MUTED))
                        .build()));
            }
        }
        if (lines.size() == 2) {
            lines.add(Component.text("No rank-based permission rules matched this player.", CommandStyle.MUTED));
        }
        return CommandStyle.lines(lines);
    }

    private Component effect(String effect) {
        return "allow".equals(effect)
                ? CommandStyle.chip("allowed", NamedTextColor.GREEN)
                : CommandStyle.chip("denied", NamedTextColor.RED);
    }

    private CompletableFuture<UUID> resolvePlayerId(String target) {
        return PlayerResolver.resolvePlayerId(
                players,
                playerName -> proxy.getPlayer(playerName).map(com.velocitypowered.api.proxy.Player::getUniqueId),
                target
        );
    }

    private Void fail(Invocation invocation, Throwable exception) {
        logger.warn("Failed to show permissions.", exception);
        invocation.source().sendMessage(CommandStyle.error("show permissions", exception));
        return null;
    }

    private record PermissionView(
            InferrisPlayer player,
            List<PermissionNode> nodes,
            List<PermissionRule> rules
    ) {
    }
}
