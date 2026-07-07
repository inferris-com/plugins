package com.inferris.common.rest.api;

import com.inferris.common.rest.dto.common.ApiEnvelope;
import com.inferris.common.rest.dto.common.ApiListEnvelope;
import com.inferris.common.rest.dto.server.ServerDto;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import java.util.UUID;

public interface ServerApi {
    @GET("servers")
    Call<ApiListEnvelope<ServerDto.ServerResponse>> listServers();

    @POST("servers")
    Call<ApiEnvelope<ServerDto.ServerResponse>> createServer(@Body ServerDto.CreateServerRequest body);

    @POST("servers/register")
    Call<ApiEnvelope<ServerDto.ServerResponse>> registerServer(@Body ServerDto.CreateServerRequest body);

    @GET("servers/{serverId}")
    Call<ApiEnvelope<ServerDto.ServerResponse>> getServer(@Path("serverId") UUID serverId);

    @GET("servers/by-name/{serverName}")
    Call<ApiEnvelope<ServerDto.ServerResponse>> getServerByName(@Path("serverName") String serverName);

    @PATCH("servers/{serverId}")
    Call<ApiEnvelope<ServerDto.ServerResponse>> updateServer(
            @Path("serverId") UUID serverId,
            @Body ServerDto.UpdateServerRequest body
    );

    @DELETE("servers/{serverId}")
    Call<Void> deleteServer(@Path("serverId") UUID serverId);

    @GET("servers/{serverId}/access")
    Call<ApiEnvelope<ServerDto.AccessResponse>> getAccess(@Path("serverId") UUID serverId);

    @PUT("servers/{serverId}/access")
    Call<ApiEnvelope<ServerDto.AccessResponse>> replaceAccess(
            @Path("serverId") UUID serverId,
            @Body ServerDto.ReplaceAccessRequest body
    );

    @DELETE("servers/{serverId}/access")
    Call<Void> deleteAccess(@Path("serverId") UUID serverId);

    @GET("servers/{serverId}/lockdown")
    Call<ApiEnvelope<ServerDto.LockdownResponse>> getLockdown(@Path("serverId") UUID serverId);

    @GET("servers/lockdowns/global/active")
    Call<ApiEnvelope<ServerDto.LockdownResponse>> getActiveGlobalLockdown();

    @POST("servers/{serverId}/lockdown")
    Call<ApiEnvelope<ServerDto.LockdownResponse>> createLockdown(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("serverId") UUID serverId,
            @Body ServerDto.CreateLockdownRequest body
    );

    @POST("servers/{serverId}/player-sessions")
    Call<ApiEnvelope<ServerDto.PlayerSessionResponse>> startPlayerSession(
            @Path("serverId") UUID serverId,
            @Body ServerDto.CreatePlayerSessionRequest body
    );

    @DELETE("servers/{serverId}/player-sessions/{mojangId}")
    Call<Void> endPlayerSession(
            @Path("serverId") UUID serverId,
            @Path("mojangId") UUID mojangId
    );

    @POST("servers/{serverId}/heartbeat")
    Call<ApiEnvelope<ServerDto.ServerHeartbeatResponse>> heartbeat(
            @Path("serverId") UUID serverId,
            @Body ServerDto.ServerHeartbeatRequest body
    );

    @PATCH("servers/{serverId}/lockdown")
    Call<ApiEnvelope<ServerDto.LockdownResponse>> updateLockdown(
            @Path("serverId") UUID serverId,
            @Body ServerDto.UpdateLockdownRequest body
    );

    @DELETE("servers/{serverId}/lockdown")
    Call<Void> deleteLockdown(@Path("serverId") UUID serverId);
}
