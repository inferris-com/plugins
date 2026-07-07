package com.inferris.common.rest.client;

import com.inferris.common.rest.api.ActorApi;
import com.inferris.common.rest.dto.actor.ActorDto;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ActorClient {
    private final ActorApi api;

    public ActorClient(ActorApi api) {
        this.api = Objects.requireNonNull(api, "api");
    }

    public CompletableFuture<ActorDto.ActorResponse> getActor(UUID actorId) {
        return ApiCallExecutor.data(api.getActor(actorId));
    }

    public CompletableFuture<ActorDto.ActorResponse> getActorByPlayer(UUID playerId) {
        return ApiCallExecutor.data(api.getActorByPlayer(playerId));
    }

    public CompletableFuture<ActorDto.ActorResponse> updateActor(UUID actorId, ActorDto.UpdateActorRequest request) {
        return ApiCallExecutor.data(api.updateActor(actorId, request));
    }
}
