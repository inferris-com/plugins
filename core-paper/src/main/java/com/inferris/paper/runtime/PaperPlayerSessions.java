package com.inferris.paper.runtime;

import com.google.inject.Inject;
import com.inferris.common.rest.generated.dto.RecordServerInstanceMetricsRequest;
import com.inferris.common.rest.generated.dto.RefreshServerInstanceHeartbeatRequest;
import com.inferris.common.rest.generated.dto.ReconcileServerInstancePresenceRequest;
import com.inferris.common.service.ServerHeartbeatMetrics;
import com.inferris.common.service.ServerInstanceSession;
import com.inferris.common.service.ServerService;
import com.inferris.paper.InferrisPaperPlugin;
import com.inferris.paper.config.InferrisPaperConfig;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.slf4j.Logger;

import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

public class PaperPlayerSessions implements AutoCloseable {
    private static final long HEARTBEAT_INITIAL_DELAY_TICKS = 20L * 30L;
    private static final long HEARTBEAT_INTERVAL_TICKS = 20L * 60L;
    private static final int HEARTBEAT_INTERVAL_MS = 60_000;

    private final InferrisPaperPlugin plugin;
    private final Logger logger;
    private final InferrisPaperConfig config;
    private final ServerService servers;
    private final PaperTaskExecutor executor;
    private final String bootId = UUID.randomUUID().toString();
    private final AtomicInteger nextSnapshotSequence = new AtomicInteger(1);
    private volatile CompletableFuture<ServerInstanceSession> instance;
    private volatile BukkitTask heartbeatTask;

    @Inject
    public PaperPlayerSessions(
            InferrisPaperPlugin plugin,
            Logger logger,
            InferrisPaperConfig config,
            ServerService servers,
            PaperTaskExecutor executor
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.config = Objects.requireNonNull(config, "config");
        this.servers = Objects.requireNonNull(servers, "servers");
        this.executor = Objects.requireNonNull(executor, "executor");
    }

    public void startHeartbeat() {
        instance();
        if (heartbeatTask != null) {
            return;
        }
        heartbeatTask = plugin.getServer().getScheduler().runTaskTimer(
                plugin,
                this::heartbeatOnlinePlayers,
                HEARTBEAT_INITIAL_DELAY_TICKS,
                HEARTBEAT_INTERVAL_TICKS
        );
    }

    public CompletableFuture<Void> start(Player player) {
        Objects.requireNonNull(player, "player");
        return instance().thenApply(_session -> null);
    }

    public CompletableFuture<Void> end(UUID mojangId) {
        return CompletableFuture.completedFuture(null);
    }

    public void heartbeatOnlinePlayers() {
        var onlineMojangIds = plugin.getServer().getOnlinePlayers().stream()
                .map(Player::getUniqueId)
                .map(UUID::toString)
                .toList();
        instance()
                .thenCompose(session -> servers.heartbeatServerInstance(
                                session,
                                new RefreshServerInstanceHeartbeatRequest()
                                        .heartbeatIntervalMs(HEARTBEAT_INTERVAL_MS)
                                        .runtimePort(config.serverPort())
                                        .version(config.serverVersion())
                        )
                        .thenCompose(_heartbeat -> servers.recordServerInstanceMetrics(session, metrics()))
                        .thenCompose(_metrics -> servers.reconcileServerInstancePresence(
                                session,
                                new ReconcileServerInstancePresenceRequest()
                                        .observedAtMs(String.valueOf(System.currentTimeMillis()))
                                        .snapshotSequence(nextSnapshotSequence.getAndIncrement())
                                        .onlineMojangIds(onlineMojangIds)
                        )))
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to send Inferris Paper instance heartbeat.", exception);
                    return null;
                }, executor);
    }

    @Override
    public void close() {
        BukkitTask task = heartbeatTask;
        if (task != null) {
            task.cancel();
            heartbeatTask = null;
        }
    }

    private RecordServerInstanceMetricsRequest metrics() {
        RecordServerInstanceMetricsRequest metrics = ServerHeartbeatMetrics.create(
                plugin.getServer().getOnlinePlayers().size(),
                plugin.getServer().getMaxPlayers()
        );
        double[] tps = plugin.getServer().getTPS();
        if (tps.length > 0) {
            metrics.tps1m(ServerHeartbeatMetrics.decimal(tps[0]));
        }
        if (tps.length > 1) {
            metrics.tps5m(ServerHeartbeatMetrics.decimal(tps[1]));
        }
        if (tps.length > 2) {
            metrics.tps15m(ServerHeartbeatMetrics.decimal(tps[2]));
        }
        metrics.msptAvg(ServerHeartbeatMetrics.decimal(plugin.getServer().getAverageTickTime()));
        metrics.msptP95(ServerHeartbeatMetrics.decimal(p95Mspt(plugin.getServer().getTickTimes())));

        int loadedChunks = plugin.getServer().getWorlds().stream()
                .mapToInt(World::getChunkCount)
                .sum();
        metrics.loadedChunks(ServerHeartbeatMetrics.nonNegative(loadedChunks));
        metrics.loadedWorlds(ServerHeartbeatMetrics.nonNegative(plugin.getServer().getWorlds().size()));
        metrics.extra(ServerHeartbeatMetrics.extra("paper"));
        return metrics;
    }

    private CompletableFuture<ServerInstanceSession> instance() {
        CompletableFuture<ServerInstanceSession> current = instance;
        if (current != null) {
            return current;
        }
        synchronized (this) {
            if (instance == null) {
                instance = servers.getServerByName(config.serverName()).thenCompose(server -> servers.registerServerInstance(
                        server.id(),
                        bootId,
                        config.serverPort(),
                        config.serverVersion(),
                        HEARTBEAT_INTERVAL_MS
                ));
            }
            return instance;
        }
    }

    private static double p95Mspt(long[] tickTimes) {
        if (tickTimes.length == 0) {
            return 0.0D;
        }
        long[] sorted = Arrays.copyOf(tickTimes, tickTimes.length);
        Arrays.sort(sorted);
        int index = (int) Math.ceil(sorted.length * 0.95D) - 1;
        return sorted[Math.max(0, Math.min(sorted.length - 1, index))] / 1_000_000.0D;
    }
}
