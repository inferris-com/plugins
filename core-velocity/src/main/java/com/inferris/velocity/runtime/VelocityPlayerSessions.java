package com.inferris.velocity.runtime;

import com.google.inject.Inject;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.generated.dto.RecordServerInstanceEventRequest;
import com.inferris.common.rest.generated.dto.RecordServerInstanceMetricsRequest;
import com.inferris.common.rest.generated.dto.RefreshServerInstanceHeartbeatRequest;
import com.inferris.common.rest.generated.dto.ReconcileServerInstancePresenceRequest;
import com.inferris.common.service.ServerHeartbeatMetrics;
import com.inferris.common.service.ServerInstanceSession;
import com.inferris.common.service.ServerService;
import com.inferris.velocity.config.InferrisVelocityConfig;
import com.inferris.velocity.di.InferrisPlugin;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.scheduler.ScheduledTask;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class VelocityPlayerSessions implements AutoCloseable {
    private static final int HEARTBEAT_INTERVAL_MS = 60_000;

    private final Object plugin;
    private final ProxyServer proxy;
    private final Logger logger;
    private final InferrisVelocityConfig config;
    private final ServerService servers;
    private final VelocityTaskExecutor executor;
    private final ConcurrentMap<UUID, ActorCredential> credentials = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, CompletableFuture<ActorCredential>> pendingStarts = new ConcurrentHashMap<>();
    private final AtomicInteger nextEventSequence = new AtomicInteger(1);
    private volatile CompletableFuture<ServerInstanceSession> instance;
    private volatile CompletableFuture<Void> eventTail = CompletableFuture.completedFuture(null);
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
        instance();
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
                .thenCompose(serverId -> recordEvent(
                        RecordServerInstanceEventRequest.TypeEnum.NETWORK_SESSION_STARTED,
                        "network-start-" + mojangId + "-" + System.currentTimeMillis(),
                        Map.of(
                                "mojangId", mojangId.toString(),
                                "username", player.getUsername(),
                                "proxyServerId", serverId.toString()
                        )
                ))
                .thenApply(_ignored -> {
                    ActorCredential credential = new ActorCredential(mojangId.toString());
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

    public CompletableFuture<Void> connectBackend(Player player, RegisteredServer backend) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(backend, "backend");
        return start(player)
                .thenCompose(_credential -> currentServerId())
                .thenCompose(proxyServerId -> servers.getServerByName(backend.getServerInfo().getName())
                        .thenCompose(backendServer -> recordEvent(
                                RecordServerInstanceEventRequest.TypeEnum.BACKEND_CONNECTED,
                                "backend-connect-" + player.getUniqueId() + "-" + backendServer.id() + "-" + System.currentTimeMillis(),
                                Map.of(
                                        "mojangId", player.getUniqueId().toString(),
                                        "username", player.getUsername(),
                                        "proxyServerId", proxyServerId.toString(),
                                        "backendServerId", backendServer.id().toString()
                                )
                        )));
    }

    public CompletableFuture<Void> end(UUID mojangId) {
        pendingStarts.remove(mojangId);
        credentials.remove(mojangId);
        return recordEvent(
                RecordServerInstanceEventRequest.TypeEnum.NETWORK_SESSION_ENDED,
                "network-end-" + mojangId + "-" + System.currentTimeMillis(),
                Map.of("mojangId", mojangId.toString())
        ).exceptionallyAsync(exception -> {
            logger.warn("Failed to end Inferris network session for {}.", mojangId, exception);
            return null;
        }, executor);
    }

    public void heartbeatOnlinePlayers() {
        List<String> onlineMojangIds = proxy.getAllPlayers().stream()
                .map(Player::getUniqueId)
                .map(UUID::toString)
                .toList();
        RecordServerInstanceMetricsRequest metrics = ServerHeartbeatMetrics.create(proxy.getPlayerCount(), null)
                .backendServerCount(ServerHeartbeatMetrics.nonNegative(proxy.getAllServers().size()))
                .extra(ServerHeartbeatMetrics.extra("velocity"));
        instance()
                .thenCompose(session -> servers.heartbeatServerInstance(
                                session,
                                new RefreshServerInstanceHeartbeatRequest()
                                        .heartbeatIntervalMs(HEARTBEAT_INTERVAL_MS)
                                        .runtimePort(config.serverPort())
                                        .version(config.serverVersion())
                        )
                        .thenCompose(_heartbeat -> servers.recordServerInstanceMetrics(session, metrics))
                        .thenCompose(_metrics -> servers.reconcileServerInstancePresence(
                                session,
                                new ReconcileServerInstancePresenceRequest().onlineMojangIds(onlineMojangIds)
                        )))
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to send Inferris Velocity instance heartbeat.", exception);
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
            end(mojangId);
        }
        recordEvent(
                RecordServerInstanceEventRequest.TypeEnum.SERVER_STOPPED,
                "server-stopped-" + System.currentTimeMillis(),
                Map.of()
        ).exceptionallyAsync(exception -> {
            logger.warn("Failed to report Inferris Velocity instance stop.", exception);
            return null;
        }, executor);
    }

    private CompletableFuture<ServerInstanceSession> instance() {
        CompletableFuture<ServerInstanceSession> current = instance;
        if (current != null) {
            return current;
        }
        synchronized (this) {
            if (instance == null) {
                instance = currentServerId().thenCompose(serverId -> servers.registerServerInstance(
                        serverId,
                        config.serverPort(),
                        config.serverVersion(),
                        HEARTBEAT_INTERVAL_MS
                ));
            }
            return instance;
        }
    }

    private CompletableFuture<Void> recordEvent(
            RecordServerInstanceEventRequest.TypeEnum type,
            String eventId,
            Map<String, Object> payload
    ) {
        synchronized (this) {
            int sequence = nextEventSequence.getAndIncrement();
            eventTail = eventTail
                    .thenCompose(_ignored -> instance())
                    .thenCompose(session -> servers.recordServerInstanceEvent(
                            session,
                            new RecordServerInstanceEventRequest()
                                    .eventId(eventId)
                                    .sequence(sequence)
                                    .type(type)
                                    .occurredAtMs(Long.toString(System.currentTimeMillis()))
                                    .payload(payload)
                    ))
                    .thenApply(_response -> null);
            return eventTail;
        }
    }

    private CompletableFuture<UUID> currentServerId() {
        return servers.getServerByName(config.serverName()).thenApply(server -> server.id());
    }
}
