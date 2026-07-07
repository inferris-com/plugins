package com.inferris.common.service;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.inferris.common.domain.actor.Actor;
import com.inferris.common.rest.ApiCallExecutor;
import com.inferris.common.rest.generated.api.ActorsApi;
import com.inferris.common.rest.generated.dto.GetActorByPlayerId200Response;
import com.inferris.common.rest.generated.dto.UpdateActorRequest;
import com.inferris.common.rest.mapper.DomainMappers;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ActorService {
    private final ActorsApi api;
    private final AsyncCache<UUID, Actor> actorsById;
    private final AsyncCache<UUID, Actor> actorsByPlayerId;

    public ActorService(ActorsApi api, CacheSettings cacheSettings) {
        this.api = Objects.requireNonNull(api, "api");
        Objects.requireNonNull(cacheSettings, "cacheSettings");
        this.actorsById = Caffeine.newBuilder().expireAfterWrite(cacheSettings.actorTtl()).buildAsync();
        this.actorsByPlayerId = Caffeine.newBuilder().expireAfterWrite(cacheSettings.actorTtl()).buildAsync();
    }

    public CompletableFuture<Actor> getActor(UUID actorId) {
        return actorsById.get(actorId, (_key, _executor) -> ApiCallExecutor.data(api.getActor(actorId.toString()), GetActorByPlayerId200Response::getData)
                .thenApply(DomainMappers::actor));
    }

    public CompletableFuture<Actor> getActorByPlayer(UUID playerId) {
        return actorsByPlayerId.get(playerId, (_key, _executor) -> ApiCallExecutor.data(api.getActorByPlayerId(playerId.toString()), GetActorByPlayerId200Response::getData)
                .thenApply(DomainMappers::actor));
    }

    public CompletableFuture<Actor> updateActor(UUID actorId, UpdateActorRequest request) {
        return ApiCallExecutor.data(api.updateActor(actorId.toString(), request), GetActorByPlayerId200Response::getData).thenApply(DomainMappers::actor).thenApply(actor -> {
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
