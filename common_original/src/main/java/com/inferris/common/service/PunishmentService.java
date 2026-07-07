package com.inferris.common.service;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.inferris.common.domain.punishment.Punishment;
import com.inferris.common.rest.client.PunishmentClient;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.dto.punishment.PunishmentDto;
import com.inferris.common.rest.mapper.DomainMappers;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class PunishmentService {
    private final PunishmentClient client;
    private final AsyncCache<UUID, Punishment> punishmentsById;
    private final AsyncCache<ActivePunishmentKey, Optional<Punishment>> activePunishmentsByActor;

    public PunishmentService(PunishmentClient client, CacheSettings cacheSettings) {
        this.client = Objects.requireNonNull(client, "client");
        Objects.requireNonNull(cacheSettings, "cacheSettings");
        this.punishmentsById = Caffeine.newBuilder().expireAfterWrite(cacheSettings.punishmentTtl()).buildAsync();
        this.activePunishmentsByActor = Caffeine.newBuilder().expireAfterWrite(cacheSettings.punishmentTtl()).buildAsync();
    }

    public CompletableFuture<List<Punishment>> listPunishments(Map<String, String> query) {
        return client.listPunishments(query).thenApply(rows -> rows.stream().map(DomainMappers::punishment).toList());
    }

    public CompletableFuture<Punishment> getPunishment(UUID punishmentId) {
        return punishmentsById.get(punishmentId, (_key, _executor) -> client.getPunishment(punishmentId).thenApply(DomainMappers::punishment));
    }

    public CompletableFuture<Optional<Punishment>> getActiveBan(UUID subjectActorId) {
        return getActivePunishmentByActor(subjectActorId, "ban");
    }

    public CompletableFuture<Optional<Punishment>> getActiveMute(UUID subjectActorId) {
        return getActivePunishmentByActor(subjectActorId, "mute");
    }

    public CompletableFuture<Optional<Punishment>> getActivePunishmentByActor(
            UUID subjectActorId,
            String type
    ) {
        ActivePunishmentKey key = new ActivePunishmentKey(subjectActorId, type);
        return activePunishmentsByActor.get(key, (_key, _executor) -> listActivePunishments(
                Map.of(
                        "subjectActorId", subjectActorId.toString(),
                        "type", type,
                        "active", "true",
                        "limit", "1"
                )
        ));
    }

    public CompletableFuture<Optional<Punishment>> getActivePunishmentByPlayer(
            UUID subjectPlayerId,
            String type
    ) {
        return listActivePunishments(Map.of(
                "subjectPlayerId", subjectPlayerId.toString(),
                "type", type,
                "active", "true",
                "limit", "1"
        ));
    }

    public CompletableFuture<Punishment> createPunishment(
            ActorCredential credential,
            PunishmentDto.CreatePunishmentRequest request
    ) {
        return client.createPunishment(credential, request).thenApply(DomainMappers::punishment).thenApply(punishment -> {
            cache(punishment);
            return punishment;
        });
    }

    public CompletableFuture<Punishment> revokePunishment(
            ActorCredential credential,
            UUID punishmentId,
            PunishmentDto.RevokePunishmentRequest request
    ) {
        return client.revokePunishment(credential, punishmentId, request).thenApply(DomainMappers::punishment).thenApply(punishment -> {
            cache(punishment);
            return punishment;
        });
    }

    public void cache(Punishment punishment) {
        punishmentsById.put(punishment.id(), CompletableFuture.completedFuture(punishment));
    }

    public void applyEvent(Punishment punishment, boolean invalidateActive) {
        cache(punishment);
        ActivePunishmentKey key = activeKey(punishment);
        if (key == null) {
            return;
        }

        if (invalidateActive || !punishment.isActive()) {
            activePunishmentsByActor.synchronous().invalidate(key);
            return;
        }

        activePunishmentsByActor.put(key, CompletableFuture.completedFuture(Optional.of(punishment)));
    }

    public void invalidate(UUID punishmentId) {
        punishmentsById.synchronous().invalidate(punishmentId);
    }

    public void invalidateAll() {
        punishmentsById.synchronous().invalidateAll();
        activePunishmentsByActor.synchronous().invalidateAll();
    }

    private CompletableFuture<Optional<Punishment>> listActivePunishments(Map<String, String> query) {
        return listPunishments(query)
                .thenApply(punishments -> punishments.stream().findFirst());
    }

    private ActivePunishmentKey activeKey(Punishment punishment) {
        if (punishment.subjectActorId() == null || punishment.type() == null || punishment.type().isBlank()) {
            return null;
        }
        return new ActivePunishmentKey(punishment.subjectActorId(), punishment.type());
    }

    private record ActivePunishmentKey(UUID subjectActorId, String type) {
        private ActivePunishmentKey {
            Objects.requireNonNull(subjectActorId, "subjectActorId");
            Objects.requireNonNull(type, "type");
            type = type.toLowerCase(java.util.Locale.ROOT);
        }
    }
}
