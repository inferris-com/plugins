package com.inferris.paper.runtime;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.inferris.common.service.CatalogService;
import com.inferris.common.service.PlayerService;
import com.inferris.paper.InferrisPaperPlugin;
import com.inferris.paper.chat.RankPresentation;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Owns only the tab-list display name of each connected player, never tab entries or teams. */
@Singleton
public final class PaperTabListRuntime implements Listener, AutoCloseable {
    private final InferrisPaperPlugin plugin;
    private final PlayerService players;
    private final CatalogService catalog;
    private final PaperTaskExecutor executor;
    private final Logger logger;
    private final Map<UUID, Entry> entries = new HashMap<>();
    private BukkitTask task;
    private boolean closed;

    private static final class Entry {
        final Player player;
        final Component original;
        Component applied;
        boolean pending;
        Entry(Player player) { this.player = player; this.original = player.playerListName(); }
    }

    @Inject
    public PaperTabListRuntime(InferrisPaperPlugin plugin, PlayerService players, CatalogService catalog,
                               PaperTaskExecutor executor, Logger logger) {
        this.plugin = plugin;
        this.players = players;
        this.catalog = catalog;
        this.executor = executor;
        this.logger = logger;
    }

    public void start() {
        if (task != null) return;
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : plugin.getServer().getOnlinePlayers()) refresh(player);
        }, 1L, 20L * 30);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) { refresh(event.getPlayer()); }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) { entries.remove(event.getPlayer().getUniqueId()); }

    private void refresh(Player player) {
        if (closed) return;
        UUID id = player.getUniqueId();
        Entry entry = entries.computeIfAbsent(id, ignored -> new Entry(player));
        if (entry.pending) return;
        entry.pending = true;
        String username = player.getName();
        players.getPlayerByMojangId(id).thenCompose(catalog::effectiveRanks)
                .thenApply(ranks -> ranks.prefix().isEmpty() ? null : RankPresentation.name(username, ranks))
                .whenCompleteAsync((name, error) -> {
                    if (closed || entries.get(id) != entry || !player.isOnline()) return;
                    entry.pending = false;
                    if (error != null) {
                        logger.debug("Could not refresh tab-list rank for {}.", player.getName(), error);
                        return;
                    }
                    // Do not repeatedly overwrite a different plugin's subsequent customization.
                    Component current = player.playerListName();
                    if (!Objects.equals(current, entry.applied == null ? entry.original : entry.applied)) return;
                    if (name == null) {
                        if (entry.applied != null) player.playerListName(entry.original);
                        entry.applied = null;
                    } else {
                        if (!name.equals(current)) player.playerListName(name);
                        entry.applied = name;
                    }
                }, executor);
    }

    @Override
    public void close() {
        closed = true;
        if (task != null) task.cancel();
        entries.values().forEach(entry -> {
            if (entry.applied != null && entry.player.isOnline() && entry.applied.equals(entry.player.playerListName())) {
                entry.player.playerListName(entry.original);
            }
        });
        entries.clear();
    }
}
