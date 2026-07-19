package com.inferris.velocity.runtime;

import com.google.inject.Inject;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.generated.dto.BackendConnectedEventRequest;
import com.inferris.common.rest.generated.dto.BackendConnectedEventRequestPayload;
import com.inferris.common.rest.generated.dto.NetworkSessionEndedEventRequest;
import com.inferris.common.rest.generated.dto.NetworkSessionEndedEventRequestPayload;
import com.inferris.common.rest.generated.dto.NetworkSessionStartedEventRequest;
import com.inferris.common.rest.generated.dto.NetworkSessionStartedEventRequestPayload;
import com.inferris.common.rest.generated.dto.RecordServerInstanceMetricsRequest;
import com.inferris.common.rest.generated.dto.RefreshServerInstanceHeartbeatRequest;
import com.inferris.common.rest.generated.dto.ReconcileServerInstancePresenceRequest;
import com.inferris.common.rest.generated.dto.ServerInstanceEventResponse;
import com.inferris.common.rest.generated.dto.ServerInstanceEventResponseMinecraftSession;
import com.inferris.common.rest.generated.dto.ServerInstanceEventRequest;
import com.inferris.common.rest.generated.dto.ServerShuttingDownEventRequest;
import com.inferris.common.rest.generated.dto.ServerStoppedEventRequest;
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
    private final ConcurrentMap<UUID, NetworkSession> networkSessions = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, CompletableFuture<ActorCredential>> pendingStarts = new ConcurrentHashMap<>();
    private final String bootId = UUID.randomUUID().toString();
    private final AtomicInteger nextEventSequence = new AtomicInteger(1);
    private final AtomicInteger nextSnapshotSequence = new AtomicInteger(1);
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

        return pendingStarts.computeIfAbsent(mojangId, _id -> {
            UUID networkSessionId = UUID.randomUUID();
            return recordEvent(
                    "NETWORK_SESSION_STARTED",
                    "network-start-" + networkSessionId,
                    Map.of(
                            "mojangId", mojangId.toString(),
                            "username", player.getUsername(),
                            "networkSessionId", networkSessionId.toString()
                    )
            ).thenApply(response -> {
                ServerInstanceEventResponseMinecraftSession minecraftSession = response.getMinecraftSession();
                if (minecraftSession == null
                        || minecraftSession.getToken() == null
                        || minecraftSession.getNetworkSessionId() == null) {
                    throw new IllegalStateException("NETWORK_SESSION_STARTED response did not include a Minecraft session token and network session id.");
                }

                ActorCredential credential = new ActorCredential(minecraftSession.getToken());
                credentials.put(mojangId, credential);
                networkSessions.put(mojangId, new NetworkSession(minecraftSession.getNetworkSessionId()));
                return credential;
            })
                .whenComplete((_credential, exception) -> {
                    pendingStarts.remove(mojangId);
                    if (exception != null) {
                        networkSessions.remove(mojangId);
                        credentials.remove(mojangId);
                    }
                });
        });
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
                .thenCompose(_credential -> servers.getServerByName(backend.getServerInfo().getName())
                        .thenCompose(backendServer -> recordEvent(
                                "BACKEND_CONNECTED",
                                "backend-connect-" + UUID.randomUUID(),
                                Map.of(
                                        "networkSessionId", networkSessionId(player.getUniqueId()),
                                        "backendServerId", backendServer.id().toString()
                                )
                        ).thenApply(_response -> null)));
    }

    public CompletableFuture<Void> end(UUID mojangId) {
        pendingStarts.remove(mojangId);
        credentials.remove(mojangId);
        NetworkSession networkSession = networkSessions.remove(mojangId);
        if (networkSession == null) {
            return CompletableFuture.completedFuture(null);
        }

        return recordEvent(
                "NETWORK_SESSION_ENDED",
                "network-end-" + networkSession.id(),
                Map.of("networkSessionId", networkSession.id())
        ).thenApply((ServerInstanceEventResponse _response) -> (Void) null).exceptionallyAsync(exception -> {
            logger.warn("Failed to end Inferris network session for {}.", mojangId, exception);
            return (Void) null;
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
                                new ReconcileServerInstancePresenceRequest()
                                        .observedAtMs(String.valueOf(System.currentTimeMillis()))
                                        .snapshotSequence(nextSnapshotSequence.getAndIncrement())
                                        .onlineMojangIds(onlineMojangIds)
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
                "SERVER_STOPPED",
                "server-stopped-" + System.currentTimeMillis(),
                Map.of()
        ).thenApply(_response -> null).exceptionallyAsync(exception -> {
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
                        bootId,
                        config.serverPort(),
                        config.serverVersion(),
                        HEARTBEAT_INTERVAL_MS
                ));
            }
            return instance;
        }
    }

    private CompletableFuture<ServerInstanceEventResponse> recordEvent(
            String type,
            String eventId,
            Map<String, Object> payload
    ) {
        synchronized (this) {
            int sequence = nextEventSequence.getAndIncrement();
            CompletableFuture<ServerInstanceEventResponse> event = eventTail
                    .thenCompose(_ignored -> instance())
                    .thenCompose(session -> servers.recordServerInstanceEvent(
                            session,
                            eventRequest(
                                    type,
                                    eventId,
                                    sequence,
                                    Long.toString(System.currentTimeMillis()),
                                    payload
                            )
                    ));
            eventTail = event.handle((_response, _exception) -> null);
            return event;
        }
    }

    private ServerInstanceEventRequest eventRequest(
            String type,
            String eventId,
            int sequence,
            String occurredAtMs,
            Map<String, Object> payload
    ) {
        return switch (type) {
            case "NETWORK_SESSION_STARTED" -> new NetworkSessionStartedEventRequest()
                    .eventId(eventId)
                    .sequence(sequence)
                    .occurredAtMs(occurredAtMs)
                    .type(type)
                    .payload(new NetworkSessionStartedEventRequestPayload()
                            .mojangId((String) payload.get("mojangId"))
                            .username((String) payload.get("username"))
                            .networkSessionId((String) payload.get("networkSessionId")));
            case "BACKEND_CONNECTED" -> new BackendConnectedEventRequest()
                    .eventId(eventId)
                    .sequence(sequence)
                    .occurredAtMs(occurredAtMs)
                    .type(type)
                    .payload(new BackendConnectedEventRequestPayload()
                            .networkSessionId((String) payload.get("networkSessionId"))
                            .backendServerId((String) payload.get("backendServerId")));
            case "NETWORK_SESSION_ENDED" -> new NetworkSessionEndedEventRequest()
                    .eventId(eventId)
                    .sequence(sequence)
                    .occurredAtMs(occurredAtMs)
                    .type(type)
                    .payload(new NetworkSessionEndedEventRequestPayload()
                            .networkSessionId((String) payload.get("networkSessionId")));
            case "SERVER_SHUTTING_DOWN" -> new ServerShuttingDownEventRequest()
                    .eventId(eventId)
                    .sequence(sequence)
                    .occurredAtMs(occurredAtMs)
                    .type(type)
                    .payload(Map.of());
            case "SERVER_STOPPED" -> new ServerStoppedEventRequest()
                    .eventId(eventId)
                    .sequence(sequence)
                    .occurredAtMs(occurredAtMs)
                    .type(type)
                    .payload(Map.of());
            default -> throw new IllegalArgumentException("Unsupported server instance event type: " + type);
        };
    }

    private CompletableFuture<UUID> currentServerId() {
        return servers.getServerByName(config.serverName()).thenApply(server -> server.id());
    }

    private String networkSessionId(UUID mojangId) {
        NetworkSession networkSession = networkSessions.get(mojangId);
        if (networkSession == null) {
            throw new IllegalStateException("No Inferris network session is active for " + mojangId + ".");
        }
        return networkSession.id();
    }

    private record NetworkSession(String id) {
    }
}
