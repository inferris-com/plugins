package com.inferris.common.service;

import com.google.gson.JsonParser;
import com.inferris.common.domain.player.VanishedPlayer;
import com.inferris.common.redis.RedisEventBus;
import com.inferris.common.redis.RedisSubscription;

import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** API-authoritative presence snapshot. Redis messages are invalidations, not ordered state. */
public final class VanishService {
    public static final String CHANNEL = "player.events";
    public static final String SEE_PERMISSION = "inferris.vanish.see";
    private final PlayerService players;
    private final StaffAuthorizationService authorization;
    private final Supplier<CompletableFuture<List<VanishedPlayer>>> loader;
    private record Snapshot(Map<UUID, UUID> playerIds, Set<UUID> mojangIds) {}
    private volatile Snapshot snapshot;
    private CompletableFuture<Void> running;
    private CompletableFuture<Void> pending;

    public VanishService(PlayerService players, StaffAuthorizationService authorization) {
        this(players, authorization, players::listVanishedPlayers);
    }

    VanishService(PlayerService players, StaffAuthorizationService authorization,
                  Supplier<CompletableFuture<List<VanishedPlayer>>> loader) {
        this.players = players;
        this.authorization = authorization;
        this.loader = loader;
    }

    public boolean isReady() {
        return snapshot != null;
    }

    public boolean isVanished(UUID mojangId) {
        Snapshot current = snapshot;
        return current != null && current.mojangIds().contains(mojangId);
    }

    public boolean isPubliclyVisible(UUID mojangId) {
        Snapshot current = snapshot;
        return current != null && !current.mojangIds().contains(mojangId);
    }

    // At most one active read and one follow-up: a notification received during a
    // read must trigger another read, but bursts must not create an unbounded queue.
    public synchronized CompletableFuture<Void> refresh() {
        if (running != null) {
            if (pending == null) pending = new CompletableFuture<>();
            return pending;
        }
        var result = new CompletableFuture<Void>();
        running = result;
        load(result);
        return result;
    }

    private void load(CompletableFuture<Void> result) {
        CompletableFuture.completedFuture(null)
                .thenCompose(ignored -> loader.get())
                .thenAccept(this::applySnapshot)
                .whenComplete((ignored, error) -> {
                    CompletableFuture<Void> next;
                    synchronized (this) {
                        next = pending;
                        pending = null;
                        running = next;
                    }
                    if (error == null) result.complete(null);
                    else result.completeExceptionally(error);
                    if (next != null) load(next);
                });
    }

    private void applySnapshot(List<VanishedPlayer> rows) {
        Map<UUID, UUID> ids = rows.stream().collect(Collectors.toUnmodifiableMap(
                VanishedPlayer::id, VanishedPlayer::mojangId));
        Snapshot previous = snapshot;
        if (players != null) {
            // A periodic reconciliation also repairs cached player flags if Redis was missed.
            Set<UUID> changed = new HashSet<>(ids.keySet());
            if (previous != null) {
                changed.addAll(previous.playerIds().keySet());
                changed.removeIf(id -> java.util.Objects.equals(ids.get(id), previous.playerIds().get(id)));
            }
            changed.forEach(players::invalidate);
        }
        snapshot = new Snapshot(ids, Set.copyOf(ids.values()));
    }

    public RedisSubscription subscribe(RedisEventBus bus, Runnable refreshRequested) {
        return bus.subscribeRaw(CHANNEL, message -> {
            try {
                var event = JsonParser.parseString(message).getAsJsonObject();
                if (!"vanish.changed".equals(event.get("event").getAsString())) return;
                UUID id = UUID.fromString(event.get("playerId").getAsString());
                players.invalidate(id);
            } catch (RuntimeException malformed) {
                return;
            }
            refreshRequested.run();
        });
    }

    /** Fetch current API state instead of treating a missing or stale snapshot as visible. */
    public CompletableFuture<Boolean> status(UUID mojangId) {
        return refresh().thenApply(ignored -> isVanished(mojangId));
    }

    /** Only staff may enter vanish; an already vanished player may always leave it. */
    public CompletableFuture<Boolean> change(UUID mojangId, boolean vanished) {
        return players.getPlayerByMojangId(mojangId)
                .thenCompose(player -> (vanished ? authorization.isStaffAuthorized(player)
                        : CompletableFuture.completedFuture(true))
                        .thenCompose(allowed -> {
                            if (!allowed) return CompletableFuture.completedFuture(false);
                            return players.setVanished(player.id(), vanished)
                                    .thenCompose(ignored -> refresh())
                                    .thenApply(ignored -> true);
                        }));
    }
}
