package com.inferris.common.rest.api;

import com.inferris.common.rest.dto.common.ApiEnvelope;
import com.inferris.common.rest.dto.common.ApiListEnvelope;
import com.inferris.common.rest.dto.player.PlayerDto;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface PlayerApi {
    @GET("players")
    Call<ApiListEnvelope<PlayerDto.PlayerSummaryResponse>> listPlayers(@QueryMap Map<String, String> query);

    @GET("players/flags")
    Call<ApiListEnvelope<PlayerDto.PlayerFlagDefinitionResponse>> listFlagDefinitions(
            @Query("includeInactive") Boolean includeInactive
    );

    @GET("players/flags/encode")
    Call<ApiEnvelope<PlayerDto.PlayerFlagBitmaskResponse>> encodeFlags(
            @Query("flags") List<String> flags,
            @Query("includeInactive") Boolean includeInactive
    );

    @GET("players/flags/decode")
    Call<ApiEnvelope<PlayerDto.PlayerFlagBitmaskResponse>> decodeFlags(
            @Query("value") String value,
            @Query("includeInactive") Boolean includeInactive
    );

    @GET("players/{playerId}")
    Call<ApiEnvelope<PlayerDto.PlayerResponse>> getPlayer(@Path("playerId") UUID playerId);

    @GET("players/by-mojang/{mojangId}")
    Call<ApiEnvelope<PlayerDto.PlayerResponse>> getPlayerByMojangId(@Path("mojangId") UUID mojangId);

    @GET("players/{playerId}/profile")
    Call<ApiEnvelope<PlayerDto.PlayerProfileResponse>> getProfile(@Path("playerId") UUID playerId);

    @GET("players/{playerId}/badges")
    Call<ApiListEnvelope<PlayerDto.PlayerBadgeAssignmentResponse>> listBadges(@Path("playerId") UUID playerId);

    @GET("players/{playerId}/nicknames")
    Call<ApiListEnvelope<PlayerDto.PlayerNicknameResponse>> listNicknames(@Path("playerId") UUID playerId);

    @POST("players")
    Call<ApiEnvelope<PlayerDto.PlayerResponse>> createPlayer(@Body PlayerDto.CreatePlayerRequest body);

    @POST("players/{playerId}/badges")
    Call<ApiEnvelope<PlayerDto.PlayerBadgeAssignmentResponse>> createBadge(
            @Path("playerId") UUID playerId,
            @Body PlayerDto.CreateBadgeAssignmentRequest body
    );

    @POST("players/{playerId}/nicknames")
    Call<ApiEnvelope<PlayerDto.PlayerNicknameResponse>> createNickname(
            @Path("playerId") UUID playerId,
            @Body PlayerDto.CreatePlayerNicknameRequest body);

    @PUT("players/{playerId}/ranks/{groupKey}/{rankKey}")
    Call<ApiEnvelope<PlayerDto.PlayerRankAssignmentResponse>> replaceRank(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("playerId") UUID playerId,
            @Path("groupKey") String groupKey,
            @Path("rankKey") String rankKey,
            @Body PlayerDto.ReplaceRankAssignmentRequest body
    );

    @PATCH("players/{playerId}")
    Call<ApiEnvelope<PlayerDto.PlayerResponse>> updatePlayer(
            @Path("playerId") UUID playerId,
            @Body PlayerDto.UpdatePlayerRequest body
    );

    @PATCH("players/{playerId}/profile")
    Call<ApiEnvelope<PlayerDto.PlayerProfileResponse>> updateProfile(
            @Path("playerId") UUID playerId,
            @Body PlayerDto.UpdatePlayerProfileRequest body
    );

    @DELETE("players/{playerId}")
    Call<Void> deletePlayer(@Path("playerId") UUID playerId, @Query("hard") Boolean hard);

    @DELETE("players/{playerId}/ranks/{groupKey}/{rankKey}")
    Call<Void> deleteRank(
            @Path("playerId") UUID playerId,
            @Path("groupKey") String groupKey,
            @Path("rankKey") String rankKey
    );

    @DELETE("players/{playerId}/badges/{badgeId}")
    Call<Void> deleteBadge(@Path("playerId") UUID playerId, @Path("badgeId") int badgeId);

    @DELETE("players/{playerId}/nicknames/active")
    Call<Void> deleteNickname(@Path("playerId") UUID playerId);
}
