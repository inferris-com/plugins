package com.inferris.paper.runtime;

import com.google.inject.Inject;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.generated.dto.RefreshServerHeartbeatAndOnlineMinecraftSessionsRequest;
import com.inferris.common.rest.generated.dto.RefreshServerHeartbeatAndOnlineMinecraftSessionsRequestMetrics;
import com.inferris.common.rest.generated.dto.StartMinecraftPlayerSessionRequest;
import com.inferris.common.service.ServerHeartbeatMetrics;
import com.inferris.common.service.ServerService;
import com.inferris.paper.InferrisPaperPlugin;
import com.inferris.paper.config.InferrisPaperConfig;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class PaperPlayerSessions implements AutoCloseable {
    private static final long HEARTBEAT_INITIAL_DELAY_TICKS = 20L * 30L;
    private static final long HEARTBEAT_INTERVAL_TICKS = 20L * 60L;

    private final InferrisPaperPlugin plugin;
    private final Logger logger;
    private final InferrisPaperConfig config;
    private final ServerService servers;
    private final PaperTaskExecutor executor;
    private final ConcurrentMap<UUID, ActorCredential> credentials = new ConcurrentHashMap<>();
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

    public CompletableFuture<ActorCredential> start(Player player) {
        Objects.requireNonNull(player, "player");
        UUID mojangId = player.getUniqueId();
        ActorCredential cached = credentials.get(mojangId);
        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }

        return currentServerId().thenCompose(serverId -> servers.startPlayerSession(
                        serverId,
                        new StartMinecraftPlayerSessionRequest()
                                .mojangId(mojangId.toString())
                                .username(player.getName())
                ))
                .thenApply(response -> {
                    ActorCredential credential = new ActorCredential(response.getToken());
                    credentials.put(mojangId, credential);
                    return credential;
                });
    }

    public CompletableFuture<ActorCredential> credentialOrStart(Player player) {
        ActorCredential credential = credentials.get(player.getUniqueId());
        return credential == null ? start(player) : CompletableFuture.completedFuture(credential);
    }

    public Optional<ActorCredential> credential(UUID mojangId) {
        return Optional.ofNullable(credentials.get(mojangId));
    }

    public CompletableFuture<Void> end(UUID mojangId) {
        credentials.remove(mojangId);
        return currentServerId()
                .thenCompose(serverId -> servers.endPlayerSession(serverId, mojangId))
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to end Inferris player session for {}.", mojangId, exception);
                    return null;
                }, executor);
    }

    public void heartbeatOnlinePlayers() {
        List<UUID> onlineMojangIds = plugin.getServer().getOnlinePlayers().stream()
                .map(Player::getUniqueId)
                .toList();
        currentServerId()
                .thenCompose(serverId -> servers.heartbeat(
                        serverId,
                        new RefreshServerHeartbeatAndOnlineMinecraftSessionsRequest()
                                .status(RefreshServerHeartbeatAndOnlineMinecraftSessionsRequest.StatusEnum.ONLINE)
                                .port(config.serverPort())
                                .version(config.serverVersion())
                                .onlineMojangIds(onlineMojangIds.stream().map(UUID::toString).toList())
                                .metrics(metrics())
                ))
                .thenAcceptAsync(response -> {
                    for (UUID mojangId : response.getMissingMojangIds()) {
                        credentials.remove(mojangId);
                    }
                }, executor)
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to send Inferris player session heartbeat.", exception);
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

        List<UUID> openSessions = new ArrayList<>(credentials.keySet());
        credentials.clear();
        for (UUID mojangId : openSessions) {
            currentServerId().thenCompose(serverId -> servers.endPlayerSession(serverId, mojangId))
                    .exceptionallyAsync(exception -> {
                        logger.warn("Failed to close Inferris player session for {}.", mojangId, exception);
                        return null;
                    }, executor);
        }
    }

    private RefreshServerHeartbeatAndOnlineMinecraftSessionsRequestMetrics metrics() {
        RefreshServerHeartbeatAndOnlineMinecraftSessionsRequestMetrics metrics = ServerHeartbeatMetrics.create(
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

    private static double p95Mspt(long[] tickTimes) {
        if (tickTimes.length == 0) {
            return 0.0D;
        }
        long[] sorted = Arrays.copyOf(tickTimes, tickTimes.length);
        Arrays.sort(sorted);
        int index = (int) Math.ceil(sorted.length * 0.95D) - 1;
        return sorted[Math.max(0, Math.min(sorted.length - 1, index))] / 1_000_000.0D;
    }

    private CompletableFuture<UUID> currentServerId() {
        return servers.getServerByName(config.serverName()).thenApply(server -> server.id());
    }
}
