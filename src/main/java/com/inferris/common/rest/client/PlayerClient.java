package com.inferris.common.rest.client;

import com.inferris.common.rest.api.PlayerApi;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.dto.player.PlayerDto;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class PlayerClient {
    private final PlayerApi api;

    public PlayerClient(PlayerApi api) {
        this.api = Objects.requireNonNull(api, "api");
    }

    public CompletableFuture<List<PlayerDto.PlayerSummaryResponse>> listPlayers(Map<String, String> query) {
        return ApiCallExecutor.list(api.listPlayers(query));
    }

    public CompletableFuture<List<PlayerDto.PlayerFlagDefinitionResponse>> listFlagDefinitions(Boolean includeInactive) {
        return ApiCallExecutor.list(api.listFlagDefinitions(includeInactive));
    }

    public CompletableFuture<PlayerDto.PlayerResponse> getPlayer(UUID playerId) {
        return ApiCallExecutor.data(api.getPlayer(playerId));
    }

    public CompletableFuture<PlayerDto.PlayerResponse> getPlayerByMojangId(UUID mojangId) {
        return ApiCallExecutor.data(api.getPlayerByMojangId(mojangId));
    }

    public CompletableFuture<PlayerDto.PlayerProfileResponse> getProfile(UUID playerId) {
        return ApiCallExecutor.data(api.getProfile(playerId));
    }

    public CompletableFuture<List<PlayerDto.PlayerBadgeAssignmentResponse>> listBadges(UUID playerId) {
        return ApiCallExecutor.list(api.listBadges(playerId));
    }

    public CompletableFuture<List<PlayerDto.PlayerNicknameResponse>> listNicknames(UUID playerId) {
        return ApiCallExecutor.list(api.listNicknames(playerId));
    }

    public CompletableFuture<PlayerDto.PlayerResponse> createPlayer(PlayerDto.CreatePlayerRequest request) {
        return ApiCallExecutor.data(api.createPlayer(request));
    }

    public CompletableFuture<PlayerDto.PlayerResponse> updatePlayer(UUID playerId, PlayerDto.UpdatePlayerRequest request) {
        return ApiCallExecutor.data(api.updatePlayer(playerId, request));
    }

    public CompletableFuture<PlayerDto.PlayerProfileResponse> updateProfile(UUID playerId, PlayerDto.UpdatePlayerProfileRequest request) {
        return ApiCallExecutor.data(api.updateProfile(playerId, request));
    }

    public CompletableFuture<PlayerDto.PlayerRankAssignmentResponse> replaceRank(
            ActorCredential credential,
            UUID playerId,
            String groupKey,
            String rankKey,
            PlayerDto.ReplaceRankAssignmentRequest request
    ) {
        return ApiCallExecutor.data(api.replaceRank(
                credential.authorizationHeader(),
                playerId,
                groupKey,
                rankKey,
                request
        ));
    }

    public CompletableFuture<PlayerDto.PlayerBadgeAssignmentResponse> createBadge(UUID playerId, PlayerDto.CreateBadgeAssignmentRequest request) {
        return ApiCallExecutor.data(api.createBadge(playerId, request));
    }

    public CompletableFuture<PlayerDto.PlayerNicknameResponse> createNickname(UUID playerId, PlayerDto.CreatePlayerNicknameRequest request) {
        return ApiCallExecutor.data(api.createNickname(playerId, request));
    }

    public CompletableFuture<Void> deletePlayer(UUID playerId, Boolean hard) {
        return ApiCallExecutor.empty(api.deletePlayer(playerId, hard));
    }

    public CompletableFuture<Void> deleteRank(UUID playerId, String groupKey, String rankKey) {
        return ApiCallExecutor.empty(api.deleteRank(playerId, groupKey, rankKey));
    }

    public CompletableFuture<Void> deleteBadge(UUID playerId, int badgeId) {
        return ApiCallExecutor.empty(api.deleteBadge(playerId, badgeId));
    }
}
