package com.inferris.common.rest.api;

import com.inferris.common.rest.dto.actor.ActorDto;
import com.inferris.common.rest.dto.common.ApiEnvelope;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.Path;

import java.util.UUID;

public interface ActorApi {
    @GET("actors/by-player/{playerId}")
    Call<ApiEnvelope<ActorDto.ActorResponse>> getActorByPlayer(@Path("playerId") UUID playerId);

    @GET("actors/{actorId}")
    Call<ApiEnvelope<ActorDto.ActorResponse>> getActor(@Path("actorId") UUID actorId);

    @PATCH("actors/{actorId}")
    Call<ApiEnvelope<ActorDto.ActorResponse>> updateActor(
            @Path("actorId") UUID actorId,
            @Body ActorDto.UpdateActorRequest body
    );
}
