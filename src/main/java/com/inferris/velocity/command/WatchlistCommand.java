package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.inferris.common.domain.watchlist.WatchlistEntry;
import com.inferris.common.rest.domain.ActorSubject;
import com.inferris.common.rest.dto.watchlist.WatchlistDto;
import com.inferris.common.service.PlayerResolver;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.WatchlistService;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class WatchlistCommand implements SimpleCommand {
    private final Logger logger;
    private final ProxyServer proxy;
    private final VelocityCommandAccess access;
    private final PlayerService players;
    private final WatchlistService watchlist;
    private final VelocityTaskExecutor executor;

    @Inject
    public WatchlistCommand(
            Logger logger,
            ProxyServer proxy,
            VelocityCommandAccess access,
            PlayerService players,
            WatchlistService watchlist,
            VelocityTaskExecutor executor
    ) {
        this.logger = logger;
        this.proxy = proxy;
        this.access = access;
        this.players = players;
        this.watchlist = watchlist;
        this.executor = executor;
    }

    @Override
    public void execute(Invocation invocation) {
        String[] args = invocation.arguments();
        if (args.length == 0) {
            invocation.source().sendMessage(Component.text("Usage: /watchlist list|add|remove|view"));
            return;
        }

        switch (args[0]) {
            case "list" -> list(invocation);
            case "add" -> add(invocation);
            case "remove" -> remove(invocation);
            case "view" -> view(invocation);
            default -> invocation.source().sendMessage(Component.text("Usage: /watchlist list|add|remove|view"));
        }
    }

    private void list(Invocation invocation) {
        access.require(invocation.source(), "players.watchlist.read")
                .thenCompose(authorized -> authorized == null
                        ? CompletableFuture.completedFuture(null)
                        : watchlist.listEntries(Map.of("active", "true", "limit", "10")))
                .thenAcceptAsync(entries -> {
                    if (entries == null) return;
                    List<Component> lines = new ArrayList<>();
                    lines.add(CommandStyle.header("Watchlist"));
                    if (entries.isEmpty()) {
                        lines.add(Component.text("No active watchlist entries.", CommandStyle.GOOD));
                        invocation.source().sendMessage(CommandStyle.lines(lines));
                        return;
                    }
                    for (WatchlistEntry entry : entries) {
                        lines.add(CommandStyle.bullet(watchlistLine(entry)));
                    }
                    invocation.source().sendMessage(CommandStyle.lines(lines));
                }, executor)
                .exceptionallyAsync(exception -> fail(invocation, "list watchlist", exception), executor);
    }

    private void add(Invocation invocation) {
        String[] args = invocation.arguments();
        if (args.length < 3) {
            invocation.source().sendMessage(Component.text("Usage: /watchlist add <player> <reason...>"));
            return;
        }
        access.require(invocation.source(), "players.watchlist.write")
                .thenCompose(authorized -> {
                    if (authorized == null) return CompletableFuture.completedFuture(null);
                    String reason = String.join(" ", Arrays.asList(args).subList(2, args.length));
                    return resolvePlayerId(args[1]).thenCompose(playerId -> watchlist.addEntry(
                            authorized.credential(),
                            WatchlistDto.AddWatchlistEntryRequest.forSubject(
                                    ActorSubject.player(playerId),
                                    reason,
                                    null,
                                    true,
                                    false,
                                    null,
                                    null
                            )
                    ));
                })
                .thenAcceptAsync(entry -> {
                    if (entry != null) {
                        invocation.source().sendMessage(CommandStyle.lines(List.of(
                                CommandStyle.header("Watchlist Added"),
                                watchlistLine(entry)
                        )));
                    }
                }, executor)
                .exceptionallyAsync(exception -> fail(invocation, "add watchlist entry", exception), executor);
    }

    private void remove(Invocation invocation) {
        String[] args = invocation.arguments();
        if (args.length < 2) {
            invocation.source().sendMessage(Component.text("Usage: /watchlist remove <player> [reason...]"));
            return;
        }
        access.require(invocation.source(), "players.watchlist.write")
                .thenCompose(authorized -> {
                    if (authorized == null) return CompletableFuture.completedFuture(null);
                    String reason = args.length > 2 ? String.join(" ", Arrays.asList(args).subList(2, args.length)) : null;
                    return resolvePlayerId(args[1]).thenCompose(playerId -> watchlist.clearEntry(
                            authorized.credential(),
                            WatchlistDto.ClearWatchlistEntryRequest.forSubject(ActorSubject.player(playerId), reason)
                    ));
                })
                .thenAcceptAsync(entry -> {
                    if (entry != null) {
                        invocation.source().sendMessage(CommandStyle.lines(List.of(
                                CommandStyle.header("Watchlist Cleared"),
                                watchlistLine(entry)
                        )));
                    }
                }, executor)
                .exceptionallyAsync(exception -> fail(invocation, "clear watchlist entry", exception), executor);
    }

    private void view(Invocation invocation) {
        String[] args = invocation.arguments();
        if (args.length != 2) {
            invocation.source().sendMessage(Component.text("Usage: /watchlist view <player>"));
            return;
        }
        access.require(invocation.source(), "players.watchlist.read")
                .thenCompose(authorized -> authorized == null
                        ? CompletableFuture.completedFuture(null)
                        : resolvePlayerId(args[1]).thenCompose(watchlist::getActiveEntryByPlayer))
                .thenAcceptAsync(entry -> {
                    if (entry != null) {
                        invocation.source().sendMessage(CommandStyle.lines(List.of(
                                CommandStyle.header("Watchlist #" + entry.id()),
                                CommandStyle.line("Subject", value(entry.subjectUsername())),
                                CommandStyle.line("Severity", value(entry.severity())),
                                CommandStyle.line("Reason", value(entry.reason())),
                                CommandStyle.line("Alerts", "join=" + entry.alertOnJoin() + " chat=" + entry.alertOnChat()),
                                CommandStyle.line("Alert note", value(entry.alertNote())),
                                CommandStyle.line("Expires", value(entry.expiresAtMs()))
                        )));
                    }
                }, executor)
                .exceptionallyAsync(exception -> fail(invocation, "view watchlist entry", exception), executor);
    }

    private CompletableFuture<UUID> resolvePlayerId(String target) {
        return PlayerResolver.resolvePlayerId(
                players,
                playerName -> proxy.getPlayer(playerName).map(com.velocitypowered.api.proxy.Player::getUniqueId),
                target
        );
    }

    private Component watchlistLine(WatchlistEntry entry) {
        return Component.text()
                .append(CommandStyle.chip("#" + entry.id(), CommandStyle.PRIMARY))
                .append(Component.text(" "))
                .append(Component.text(value(entry.subjectUsername()), CommandStyle.TEXT))
                .append(Component.text(" "))
                .append(CommandStyle.chip(value(entry.severity()), CommandStyle.BAD))
                .append(Component.text(" - ", CommandStyle.MUTED))
                .append(Component.text(value(entry.reason()), CommandStyle.TEXT))
                .build();
    }

    private Void fail(Invocation invocation, String action, Throwable exception) {
        logger.warn("Failed to {}.", action, exception);
        invocation.source().sendMessage(CommandStyle.error(action, exception));
        return null;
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
