package com.inferris.velocity.runtime;

import com.google.inject.Inject;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.generated.dto.RefreshServerHeartbeatAndOnlineMinecraftSessionsRequest;
import com.inferris.common.rest.generated.dto.StartMinecraftNetworkSessionRequest;
import com.inferris.common.service.ServerHeartbeatMetrics;
import com.inferris.common.service.ServerService;
import com.inferris.velocity.config.InferrisVelocityConfig;
import com.inferris.velocity.di.InferrisPlugin;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.scheduler.ScheduledTask;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;

public class VelocityPlayerSessions implements AutoCloseable {
    private final Object plugin;
    private final ProxyServer proxy;
    private final Logger logger;
    private final InferrisVelocityConfig config;
    private final ServerService servers;
    private final VelocityTaskExecutor executor;
    private final ConcurrentMap<UUID, ActorCredential> credentials = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, CompletableFuture<ActorCredential>> pendingStarts = new ConcurrentHashMap<>();
    private volatile ScheduledTask heartbeatTask;

    @Inject
    public VelocityPlayerSessions(
            @InferrisPlugin Object plugin,
            ProxyServer proxy,
            Logger logger,
            InferrisVelocityConfig config,
            ServerService servers,
            VelocityTaskExecutor executor
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.proxy = Objects.requireNonNull(proxy, "proxy");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.config = Objects.requireNonNull(config, "config");
        this.servers = Objects.requireNonNull(servers, "servers");
        this.executor = Objects.requireNonNull(executor, "executor");
    }

    public void startHeartbeat() {
        if (heartbeatTask != null) {
            return;
        }
        heartbeatTask = proxy.getScheduler()
                .buildTask(plugin, this::heartbeatOnlinePlayers)
                .delay(30L, TimeUnit.SECONDS)
                .repeat(60L, TimeUnit.SECONDS)
                .schedule();
    }

    public CompletableFuture<ActorCredential> start(Player player) {
        Objects.requireNonNull(player, "player");
        UUID mojangId = player.getUniqueId();
        ActorCredential cached = credentials.get(mojangId);
        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }

        return pendingStarts.computeIfAbsent(mojangId, _id -> currentServerId()
                .thenCompose(serverId -> servers.startNetworkSession(
                                serverId,
                                new StartMinecraftNetworkSessionRequest()
                                        .mojangId(mojangId.toString())
                                        .username(player.getUsername())
                        )
                )
                .thenApply(response -> {
                    ActorCredential credential = new ActorCredential(response.getToken());
                    credentials.put(mojangId, credential);
                    return credential;
                })
                .whenComplete((_credential, _exception) -> pendingStarts.remove(mojangId)));
    }

    public CompletableFuture<ActorCredential> credentialOrStart(Player player) {
        ActorCredential credential = credentials.get(player.getUniqueId());
        return credential == null ? start(player) : CompletableFuture.completedFuture(credential);
    }

    public Optional<ActorCredential> credential(UUID mojangId) {
        return Optional.ofNullable(credentials.get(mojangId));
    }

    public CompletableFuture<Void> end(UUID mojangId) {
        pendingStarts.remove(mojangId);
        credentials.remove(mojangId);
        return currentServerId()
                .thenCompose(serverId -> servers.endNetworkSession(serverId, mojangId))
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to end Inferris network session for {}.", mojangId, exception);
                    return null;
                }, executor);
    }

    public void heartbeatOnlinePlayers() {
        List<UUID> onlineMojangIds = proxy.getAllPlayers().stream()
                .map(Player::getUniqueId)
                .toList();
        var metrics = ServerHeartbeatMetrics.create(proxy.getPlayerCount(), null)
                .backendServerCount(ServerHeartbeatMetrics.nonNegative(proxy.getAllServers().size()))
                .extra(ServerHeartbeatMetrics.extra("velocity"));
        currentServerId()
                .thenCompose(serverId -> servers.heartbeat(
                        serverId,
                        new RefreshServerHeartbeatAndOnlineMinecraftSessionsRequest()
                                .status(RefreshServerHeartbeatAndOnlineMinecraftSessionsRequest.StatusEnum.ONLINE)
                                .port(config.serverPort())
                                .version(config.serverVersion())
                                .onlineMojangIds(onlineMojangIds.stream().map(UUID::toString).toList())
                                .metrics(metrics)
                ))
                .thenAcceptAsync(response -> {
                    for (UUID mojangId : response.getMissingMojangIds()) {
                        credentials.remove(mojangId);
                    }
                }, executor)
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to send Inferris network session heartbeat.", exception);
                    return null;
                }, executor);
    }

    @Override
    public void close() {
        ScheduledTask task = heartbeatTask;
        if (task != null) {
            task.cancel();
            heartbeatTask = null;
        }

        List<UUID> openSessions = new ArrayList<>(credentials.keySet());
        pendingStarts.clear();
        credentials.clear();
        for (UUID mojangId : openSessions) {
            currentServerId().thenCompose(serverId -> servers.endNetworkSession(serverId, mojangId))
                    .exceptionallyAsync(exception -> {
                        logger.warn("Failed to close Inferris network session for {}.", mojangId, exception);
                        return null;
                    }, executor);
        }
    }

    private CompletableFuture<UUID> currentServerId() {
        return servers.getServerByName(config.serverName()).thenApply(server -> server.id());
    }
}
