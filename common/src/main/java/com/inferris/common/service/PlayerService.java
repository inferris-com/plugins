package com.inferris.common.service;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.VanishedPlayer;
import com.inferris.common.rest.generated.dto.ListVanishedPlayers200Response;
import com.inferris.common.domain.player.PlayerBadgeAssignment;
import com.inferris.common.domain.player.PlayerFlagDefinition;
import com.inferris.common.domain.player.PlayerProfile;
import com.inferris.common.domain.player.PlayerRankAssignment;
import com.inferris.common.domain.player.PlayerSummary;
import com.inferris.common.rest.ApiCallExecutor;
import com.inferris.common.rest.api.AuthorizedPlayersApi;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.generated.api.PlayersApi;
import com.inferris.common.rest.generated.dto.AssignPlayerBadge201Response;
import com.inferris.common.rest.generated.dto.AssignPlayerBadgeRequest;
import com.inferris.common.rest.generated.dto.CreatePlayer201Response;
import com.inferris.common.rest.generated.dto.CreatePlayerRequest;
import com.inferris.common.rest.generated.dto.GetPlayerProfile200Response;
import com.inferris.common.rest.generated.dto.ListPlayerBadgeAssignments200Response;
import com.inferris.common.rest.generated.dto.ListPlayerFlagDefinitions200Response;
import com.inferris.common.rest.generated.dto.ListPlayers200Response;
import com.inferris.common.rest.generated.dto.ReplacePlayerRankAssignment200Response;
import com.inferris.common.rest.generated.dto.ReplacePlayerRankAssignmentRequest;
import com.inferris.common.rest.generated.dto.UpdatePlayerProfileRequest;
import com.inferris.common.rest.generated.dto.UpdatePlayerRequest;
import com.inferris.common.rest.mapper.DomainMappers;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class PlayerService {
    private final PlayersApi api;
    private final AuthorizedPlayersApi authorizedApi;
    private final AsyncCache<UUID, InferrisPlayer> playersById;
    private final AsyncCache<UUID, PlayerProfile> profilesByPlayerId;
    private final AsyncCache<Boolean, List<PlayerFlagDefinition>> flagDefinitions;

    public PlayerService(PlayersApi api, AuthorizedPlayersApi authorizedApi, CacheSettings cacheSettings) {
        this.api = Objects.requireNonNull(api, "api");
        this.authorizedApi = Objects.requireNonNull(authorizedApi, "authorizedApi");
        Objects.requireNonNull(cacheSettings, "cacheSettings");
        this.playersById = Caffeine.newBuilder().expireAfterWrite(cacheSettings.playerTtl()).buildAsync();
        this.profilesByPlayerId = Caffeine.newBuilder().expireAfterWrite(cacheSettings.playerTtl()).buildAsync();
        this.flagDefinitions = Caffeine.newBuilder().expireAfterWrite(cacheSettings.catalogTtl()).buildAsync();
    }

    public CompletableFuture<List<PlayerSummary>> listPlayers(Map<String, String> query) {
        return ApiCallExecutor.list(api.listPlayers(
                        QueryParameters.integer(query, "limit"),
                        QueryParameters.integer(query, "offset"),
                        QueryParameters.string(query, "username")
                ), ListPlayers200Response::getData)
                .thenApply(rows -> rows.stream().map(DomainMappers::playerSummary).toList());
    }

    public CompletableFuture<List<PlayerFlagDefinition>> listFlagDefinitions(boolean includeInactive) {
        return flagDefinitions.get(includeInactive, (_key, _executor) ->
                ApiCallExecutor.list(api.listPlayerFlagDefinitions(Boolean.toString(includeInactive)), ListPlayerFlagDefinitions200Response::getData)
                        .thenApply(rows -> rows.stream().map(DomainMappers::playerFlagDefinition).toList()));
    }

    public CompletableFuture<List<VanishedPlayer>> listVanishedPlayers() {
        return ApiCallExecutor.list(api.listVanishedPlayers(), ListVanishedPlayers200Response::getData)
                .thenApply(rows -> rows.stream().map(row -> new VanishedPlayer(
                        row.getId(), row.getMojangId(), row.getActorId(), row.getUsername(), row.getVanishedAtMs()
                )).toList());
    }

    public CompletableFuture<Void> setVanished(UUID playerId, boolean vanished) {
        return ApiCallExecutor.empty(vanished ? api.vanishPlayer(playerId.toString()) : api.unvanishPlayer(playerId.toString()))
                .thenRun(() -> invalidate(playerId));
    }

    public CompletableFuture<InferrisPlayer> getPlayer(UUID playerId) {
        return playersById.get(playerId, (_key, _executor) -> ApiCallExecutor.data(api.getPlayer(playerId.toString()), CreatePlayer201Response::getData)
                .thenApply(DomainMappers::player));
    }

    public CompletableFuture<InferrisPlayer> getPlayerByMojangId(UUID mojangId) {
        return ApiCallExecutor.data(api.getPlayerByMojangUuid(mojangId.toString()), CreatePlayer201Response::getData).thenApply(DomainMappers::player).thenApply(player -> {
            cache(player);
            return player;
        });
    }

    public CompletableFuture<PlayerProfile> getProfile(UUID playerId) {
        return profilesByPlayerId.get(playerId, (_key, _executor) -> ApiCallExecutor.data(api.getPlayerProfile(playerId.toString()), GetPlayerProfile200Response::getData)
                .thenApply(DomainMappers::playerProfile));
    }

    public CompletableFuture<List<PlayerBadgeAssignment>> listBadges(UUID playerId) {
        return ApiCallExecutor.list(api.listPlayerBadgeAssignments(playerId.toString()), ListPlayerBadgeAssignments200Response::getData)
                .thenApply(rows -> rows.stream().map(DomainMappers::playerBadgeAssignment).toList());
    }

    public CompletableFuture<InferrisPlayer> createPlayer(CreatePlayerRequest request) {
        return ApiCallExecutor.data(api.createPlayer(request), CreatePlayer201Response::getData).thenApply(DomainMappers::player).thenApply(player -> {
            cache(player);
            return player;
        });
    }

    public CompletableFuture<InferrisPlayer> updatePlayer(UUID playerId, UpdatePlayerRequest request) {
        return ApiCallExecutor.data(api.updatePlayer(playerId.toString(), request), CreatePlayer201Response::getData).thenApply(DomainMappers::player).thenApply(player -> {
            cache(player);
            return player;
        });
    }

    public CompletableFuture<PlayerProfile> updateProfile(UUID playerId, UpdatePlayerProfileRequest request) {
        return ApiCallExecutor.data(api.updatePlayerProfile(playerId.toString(), request), GetPlayerProfile200Response::getData).thenApply(DomainMappers::playerProfile).thenApply(profile -> {
            profilesByPlayerId.put(playerId, CompletableFuture.completedFuture(profile));
            playersById.synchronous().invalidate(playerId);
            return profile;
        });
    }

    public CompletableFuture<PlayerRankAssignment> replaceRank(
            ActorCredential credential,
            UUID playerId,
            String groupKey,
            String rankKey,
            ReplacePlayerRankAssignmentRequest request
    ) {
        return ApiCallExecutor.data(authorizedApi.replacePlayerRankAssignment(Objects.requireNonNull(credential, "credential").authorizationHeader(), playerId.toString(), groupKey, rankKey, request), ReplacePlayerRankAssignment200Response::getData).thenApply(DomainMappers::playerRankAssignment).thenApply(assignment -> {
            playersById.synchronous().invalidate(playerId);
            return assignment;
        });
    }

    public CompletableFuture<PlayerBadgeAssignment> createBadge(UUID playerId, AssignPlayerBadgeRequest request) {
        return ApiCallExecutor.data(api.assignPlayerBadge(playerId.toString(), request), AssignPlayerBadge201Response::getData).thenApply(DomainMappers::playerBadgeAssignment).thenApply(badge -> {
            playersById.synchronous().invalidate(playerId);
            return badge;
        });
    }

    public CompletableFuture<Void> deletePlayer(UUID playerId) {
        return ApiCallExecutor.empty(api.deletePlayer(playerId.toString(), "false")).thenRun(() -> invalidate(playerId));
    }

    public CompletableFuture<Void> deleteRank(ActorCredential credential, UUID playerId, String groupKey, String rankKey) {
        return ApiCallExecutor.empty(authorizedApi.deletePlayerRankAssignment(
                        Objects.requireNonNull(credential, "credential").authorizationHeader(), playerId.toString(), groupKey, rankKey))
                .thenRun(() -> playersById.synchronous().invalidate(playerId));
    }

    public CompletableFuture<Void> deleteBadge(UUID playerId, int badgeId) {
        return ApiCallExecutor.empty(api.deletePlayerBadgeAssignment(playerId.toString(), badgeId))
                .thenRun(() -> playersById.synchronous().invalidate(playerId));
    }

    public void invalidate(UUID playerId) {
        playersById.synchronous().invalidate(playerId);
        profilesByPlayerId.synchronous().invalidate(playerId);
    }

    public void invalidateAll() {
        playersById.synchronous().invalidateAll();
        profilesByPlayerId.synchronous().invalidateAll();
        flagDefinitions.synchronous().invalidateAll();
    }

    private void cache(InferrisPlayer player) {
        playersById.put(player.id(), CompletableFuture.completedFuture(player));
        if (player.profile() != null) {
            profilesByPlayerId.synchronous().invalidate(player.id());
        }
    }
}
