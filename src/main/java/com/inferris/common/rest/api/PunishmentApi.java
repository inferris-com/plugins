package com.inferris.common.rest.api;

import com.inferris.common.rest.dto.common.ApiEnvelope;
import com.inferris.common.rest.dto.common.ApiListEnvelope;
import com.inferris.common.rest.dto.punishment.PunishmentDto;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.QueryMap;

import java.util.Map;
import java.util.UUID;

public interface PunishmentApi {
    @GET("punishments")
    Call<ApiListEnvelope<PunishmentDto.PunishmentResponse>> listPunishments(@QueryMap Map<String, String> query);

    @GET("punishments/{punishmentId}")
    Call<ApiEnvelope<PunishmentDto.PunishmentResponse>> getPunishment(@Path("punishmentId") UUID punishmentId);

    @POST("punishments")
    Call<ApiEnvelope<PunishmentDto.PunishmentResponse>> createPunishment(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Body PunishmentDto.CreatePunishmentRequest body
    );

    @POST("punishments/{punishmentId}/revoke")
    Call<ApiEnvelope<PunishmentDto.PunishmentResponse>> revokePunishment(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("punishmentId") UUID punishmentId,
            @Body PunishmentDto.RevokePunishmentRequest body
    );
}
