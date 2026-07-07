package com.inferris.common.service;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.inferris.common.domain.actor.Actor;
import com.inferris.common.rest.client.ActorClient;
import com.inferris.common.rest.dto.actor.ActorDto;
import com.inferris.common.rest.mapper.DomainMappers;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ActorService {
    private final ActorClient client;
    private final AsyncCache<UUID, Actor> actorsById;
    private final AsyncCache<UUID, Actor> actorsByPlayerId;

    public ActorService(ActorClient client, CacheSettings cacheSettings) {
        this.client = Objects.requireNonNull(client, "client");
        Objects.requireNonNull(cacheSettings, "cacheSettings");
        this.actorsById = Caffeine.newBuilder().expireAfterWrite(cacheSettings.actorTtl()).buildAsync();
        this.actorsByPlayerId = Caffeine.newBuilder().expireAfterWrite(cacheSettings.actorTtl()).buildAsync();
    }

    public CompletableFuture<Actor> getActor(UUID actorId) {
        return actorsById.get(actorId, (_key, _executor) -> client.getActor(actorId).thenApply(DomainMappers::actor));
    }

    public CompletableFuture<Actor> getActorByPlayer(UUID playerId) {
        return actorsByPlayerId.get(playerId, (_key, _executor) -> client.getActorByPlayer(playerId).thenApply(DomainMappers::actor));
    }

    public CompletableFuture<Actor> updateActor(UUID actorId, ActorDto.UpdateActorRequest request) {
        return client.updateActor(actorId, request).thenApply(DomainMappers::actor).thenApply(actor -> {
            cache(actor);
            return actor;
        });
    }

    public void invalidate(UUID actorId) {
        actorsById.synchronous().invalidate(actorId);
    }

    public void invalidateAll() {
        actorsById.synchronous().invalidateAll();
        actorsByPlayerId.synchronous().invalidateAll();
    }

    private void cache(Actor actor) {
        actorsById.put(actor.id(), CompletableFuture.completedFuture(actor));
        if (actor.playerId() != null) {
            actorsByPlayerId.put(actor.playerId(), CompletableFuture.completedFuture(actor));
        }
    }
}
