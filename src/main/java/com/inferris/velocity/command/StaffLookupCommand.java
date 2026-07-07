package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.inferris.common.domain.catalog.Badge;
import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerFlagDefinition;
import com.inferris.common.domain.punishment.Punishment;
import com.inferris.common.domain.watchlist.WatchlistEntry;
import com.inferris.common.service.CatalogService;
import com.inferris.common.service.PlayerFlagDecoder;
import com.inferris.common.service.PlayerResolver;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.PunishmentService;
import com.inferris.common.service.WatchlistService;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class StaffLookupCommand implements SimpleCommand {
    private final Logger logger;
    private final ProxyServer proxy;
    private final VelocityCommandAccess access;
    private final PlayerService players;
    private final CatalogService catalog;
    private final PunishmentService punishments;
    private final WatchlistService watchlist;
    private final VelocityTaskExecutor executor;

    @Inject
    public StaffLookupCommand(
            Logger logger,
            ProxyServer proxy,
            VelocityCommandAccess access,
            PlayerService players,
            CatalogService catalog,
            PunishmentService punishments,
            WatchlistService watchlist,
            VelocityTaskExecutor executor
    ) {
        this.logger = logger;
        this.proxy = proxy;
        this.access = access;
        this.players = players;
        this.catalog = catalog;
        this.punishments = punishments;
        this.watchlist = watchlist;
        this.executor = executor;
    }

    @Override
    public void execute(Invocation invocation) {
        String[] args = invocation.arguments();
        if (args.length != 1) {
            invocation.source().sendMessage(Component.text("Usage: /stafflookup <player>", CommandStyle.WARN));
            return;
        }
        access.require(invocation.source(), "players.lookup.staff")
                .thenCompose(authorized -> authorized == null
                        ? CompletableFuture.completedFuture(null)
                        : resolvePlayerId(args[0]).thenCompose(players::getPlayer))
                .thenCompose(player -> {
                    if (player == null) {
                        return CompletableFuture.completedFuture(null);
                    }
                    CompletableFuture<List<Badge>> badges = catalog.listBadges(true);
                    CompletableFuture<List<Rank>> ranks = catalog.listAllRanks();
                    CompletableFuture<List<PlayerFlagDefinition>> flags = players.listFlagDefinitions(true);
                    CompletableFuture<List<Punishment>> activePunishments = punishments.listPunishments(Map.of(
                            "subjectPlayerId", player.id().toString(),
                            "active", "true",
                            "limit", "5"
                    ));
                    CompletableFuture<Optional<WatchlistEntry>> activeWatchlist = watchlist.getActiveEntryByPlayer(player.id())
                            .thenApply(Optional::of)
                            .exceptionally(_exception -> Optional.empty());
                    return CompletableFuture.allOf(badges, ranks, flags, activePunishments, activeWatchlist)
                            .thenApply(_ignored -> new StaffView(
                                    player,
                                    badges.join(),
                                    ranks.join(),
                                    flags.join(),
                                    activePunishments.join(),
                                    activeWatchlist.join()
                            ));
                })
                .thenAcceptAsync(view -> {
                    if (view != null) {
                        invocation.source().sendMessage(render(view));
                    }
                }, executor)
                .exceptionallyAsync(exception -> fail(invocation, exception), executor);
    }

    private Component render(StaffView view) {
        InferrisPlayer player = view.player();
        List<Component> lines = new ArrayList<>(ProfileRenderer.publicProfileLines(player, view.badges(), view.ranks()));
        lines.set(0, CommandStyle.header("Staff Lookup " + player.username()));
        lines.add(CommandStyle.line("Actor ID", player.actorId()));
        lines.add(CommandStyle.line("Mojang ID", player.mojangId()));
        lines.add(CommandStyle.line("Last server", player.lastServerId()));
        lines.add(CommandStyle.line("Chat channel", player.chatChannel()));
        lines.add(CommandStyle.line("Flags", flags(player.flags(), view.flags())));
        lines.add(CommandStyle.line("Active punishments", punishments(view.activePunishments())));
        lines.add(CommandStyle.line("Watchlist", watchlist(view.activeWatchlist())));
        return CommandStyle.lines(lines);
    }

    private Component flags(String bitmask, List<PlayerFlagDefinition> definitions) {
        Set<String> enabled = PlayerFlagDecoder.enabledFlagKeys(bitmask, definitions);
        List<Component> flags = definitions.stream()
                .filter(PlayerFlagDefinition::isActive)
                .filter(definition -> enabled.contains(definition.key()))
                .sorted(Comparator.comparing(PlayerFlagDefinition::key))
                .<Component>map(definition -> Component.text(definition.label(), CommandStyle.WARN)
                        .hoverEvent(Component.text(definition.description(), CommandStyle.TEXT)))
                .toList();
        return flags.isEmpty()
                ? Component.text("none", CommandStyle.MUTED)
                : CommandStyle.join(Component.text(", ", CommandStyle.MUTED), flags);
    }

    private Component punishments(List<Punishment> punishments) {
        if (punishments.isEmpty()) {
            return Component.text("none", CommandStyle.GOOD);
        }
        return CommandStyle.join(Component.text(", ", CommandStyle.MUTED), punishments.stream()
                .<Component>map(punishment -> Component.text()
                        .append(CommandStyle.chip(punishment.type(), CommandStyle.BAD))
                        .append(Component.text(" "))
                        .append(Component.text(CommandStyle.value(punishment.reason()), CommandStyle.TEXT))
                        .build())
                .toList());
    }

    private Component watchlist(Optional<WatchlistEntry> entry) {
        if (entry.isEmpty()) {
            return Component.text("none", CommandStyle.GOOD);
        }
        WatchlistEntry watchlist = entry.get();
        return Component.text()
                .append(CommandStyle.chip(CommandStyle.value(watchlist.severity()), NamedTextColor.RED))
                .append(Component.text(" "))
                .append(Component.text(CommandStyle.value(watchlist.reason()), CommandStyle.TEXT))
                .append(Component.text(" note=", CommandStyle.MUTED))
                .append(Component.text(CommandStyle.value(watchlist.alertNote()), CommandStyle.TEXT))
                .build();
    }

    private CompletableFuture<UUID> resolvePlayerId(String target) {
        return PlayerResolver.resolvePlayerId(
                players,
                playerName -> proxy.getPlayer(playerName).map(com.velocitypowered.api.proxy.Player::getUniqueId),
                target
        );
    }

    private Void fail(Invocation invocation, Throwable exception) {
        logger.warn("Failed to show staff lookup.", exception);
        invocation.source().sendMessage(CommandStyle.error("show staff lookup", exception));
        return null;
    }

    private record StaffView(
            InferrisPlayer player,
            List<Badge> badges,
            List<Rank> ranks,
            List<PlayerFlagDefinition> flags,
            List<Punishment> activePunishments,
            Optional<WatchlistEntry> activeWatchlist
    ) {
    }
}
