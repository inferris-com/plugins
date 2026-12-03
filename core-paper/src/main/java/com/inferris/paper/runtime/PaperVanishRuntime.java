package com.inferris.paper.runtime;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.inferris.common.redis.RedisEventBus;
import com.inferris.common.redis.RedisSubscription;
import com.inferris.common.service.VanishService;
import com.inferris.paper.InferrisPaperPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;
import org.slf4j.Logger;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Singleton
public final class PaperVanishRuntime implements Listener, AutoCloseable {
    private final InferrisPaperPlugin plugin;
    private final VanishService vanish;
    private final RedisEventBus bus;
    private final Logger logger;
    private BukkitTask timer;
    private RedisSubscription subscription;
    private volatile boolean active;
    private volatile Set<UUID> onlineIds = Set.of();

    @Inject
    public PaperVanishRuntime(InferrisPaperPlugin plugin, VanishService vanish, RedisEventBus bus, Logger logger) {
        this.plugin = plugin;
        this.vanish = vanish;
        this.bus = bus;
        this.logger = logger;
    }

    public void start() {
        active = true;
        subscription = vanish.subscribe(bus, this::refresh);
        timer = plugin.getServer().getScheduler().runTaskTimer(plugin, this::refresh, 0L, 100L);
        apply();
    }

    public void refresh() {
        if (!active) return;
        vanish.refresh().whenComplete((ignored, error) -> {
            if (!active) return;
            if (error != null) {
                logger.warn("Could not reconcile vanished players.", error);
                return;
            }
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (active) apply();
            });
        });
    }

    public void apply() {
        var online = plugin.getServer().getOnlinePlayers();
        onlineIds = online.stream().map(Player::getUniqueId).collect(Collectors.toUnmodifiableSet());
        for (Player viewer : online) {
            for (Player target : online) {
                if (viewer == target) continue;
                if (vanish.isPubliclyVisible(target.getUniqueId()) || viewer.hasPermission(VanishService.SEE_PERMISSION)) {
                    viewer.showPlayer(plugin, target);
                } else {
                    viewer.hidePlayer(plugin, target);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {
        if (!vanish.isPubliclyVisible(event.getPlayer().getUniqueId())) event.joinMessage(null);
        apply();
        refresh();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        UUID leaving = event.getPlayer().getUniqueId();
        if (!vanish.isPubliclyVisible(leaving)) event.quitMessage(null);
        onlineIds = onlineIds.stream().filter(id -> !id.equals(leaving)).collect(Collectors.toUnmodifiableSet());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPing(PaperServerListPingEvent event) {
        // Ping runs off the main thread; only read the immutable online-ID snapshot.
        long hidden = onlineIds.stream().filter(id -> !vanish.isPubliclyVisible(id)).count();
        event.setNumPlayers(vanish.isReady() ? Math.max(0, event.getNumPlayers() - (int) hidden) : 0);
        event.getListedPlayers().removeIf(player -> !vanish.isPubliclyVisible(player.id()));
    }

    @Override
    public void close() {
        active = false;
        if (timer != null) timer.cancel();
        if (subscription != null) subscription.close();
        for (Player viewer : plugin.getServer().getOnlinePlayers()) {
            for (Player target : plugin.getServer().getOnlinePlayers()) {
                if (viewer != target) viewer.showPlayer(plugin, target);
            }
        }
    }
}
