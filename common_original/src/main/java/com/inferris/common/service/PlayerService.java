package com.inferris.common.service;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerBadgeAssignment;
import com.inferris.common.domain.player.PlayerFlagDefinition;
import com.inferris.common.domain.player.PlayerProfile;
import com.inferris.common.domain.player.PlayerRankAssignment;
import com.inferris.common.domain.player.PlayerSummary;
import com.inferris.common.rest.client.PlayerClient;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.dto.player.PlayerDto;
import com.inferris.common.rest.mapper.DomainMappers;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class PlayerService {
    private final PlayerClient client;
    private final AsyncCache<UUID, InferrisPlayer> playersById;
    private final AsyncCache<UUID, PlayerProfile> profilesByPlayerId;
    private final AsyncCache<Boolean, List<PlayerFlagDefinition>> flagDefinitions;

    public PlayerService(PlayerClient client, CacheSettings cacheSettings) {
        this.client = Objects.requireNonNull(client, "client");
        Objects.requireNonNull(cacheSettings, "cacheSettings");
        this.playersById = Caffeine.newBuilder().expireAfterWrite(cacheSettings.playerTtl()).buildAsync();
        this.profilesByPlayerId = Caffeine.newBuilder().expireAfterWrite(cacheSettings.playerTtl()).buildAsync();
        this.flagDefinitions = Caffeine.newBuilder().expireAfterWrite(cacheSettings.catalogTtl()).buildAsync();
    }

    public CompletableFuture<List<PlayerSummary>> listPlayers(Map<String, String> query) {
        return client.listPlayers(query).thenApply(rows -> rows.stream().map(DomainMappers::playerSummary).toList());
    }

    public CompletableFuture<List<PlayerFlagDefinition>> listFlagDefinitions(boolean includeInactive) {
        return flagDefinitions.get(includeInactive, (_key, _executor) ->
                client.listFlagDefinitions(includeInactive).thenApply(rows -> rows.stream().map(DomainMappers::playerFlagDefinition).toList()));
    }

    public CompletableFuture<InferrisPlayer> getPlayer(UUID playerId) {
        return playersById.get(playerId, (_key, _executor) -> client.getPlayer(playerId).thenApply(DomainMappers::player));
    }

    public CompletableFuture<InferrisPlayer> getPlayerByMojangId(UUID mojangId) {
        return client.getPlayerByMojangId(mojangId).thenApply(DomainMappers::player).thenApply(player -> {
            cache(player);
            return player;
        });
    }

    public CompletableFuture<PlayerProfile> getProfile(UUID playerId) {
        return profilesByPlayerId.get(playerId, (_key, _executor) -> client.getProfile(playerId).thenApply(DomainMappers::playerProfile));
    }

    public CompletableFuture<List<PlayerBadgeAssignment>> listBadges(UUID playerId) {
        return client.listBadges(playerId).thenApply(rows -> rows.stream().map(DomainMappers::playerBadgeAssignment).toList());
    }

    public CompletableFuture<InferrisPlayer> createPlayer(PlayerDto.CreatePlayerRequest request) {
        return client.createPlayer(request).thenApply(DomainMappers::player).thenApply(player -> {
            cache(player);
            return player;
        });
    }

    public CompletableFuture<InferrisPlayer> updatePlayer(UUID playerId, PlayerDto.UpdatePlayerRequest request) {
        return client.updatePlayer(playerId, request).thenApply(DomainMappers::player).thenApply(player -> {
            cache(player);
            return player;
        });
    }

    public CompletableFuture<PlayerProfile> updateProfile(UUID playerId, PlayerDto.UpdatePlayerProfileRequest request) {
        return client.updateProfile(playerId, request).thenApply(DomainMappers::playerProfile).thenApply(profile -> {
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
            PlayerDto.ReplaceRankAssignmentRequest request
    ) {
        return client.replaceRank(credential, playerId, groupKey, rankKey, request).thenApply(DomainMappers::playerRankAssignment).thenApply(assignment -> {
            playersById.synchronous().invalidate(playerId);
            return assignment;
        });
    }

    public CompletableFuture<PlayerBadgeAssignment> createBadge(UUID playerId, PlayerDto.CreateBadgeAssignmentRequest request) {
        return client.createBadge(playerId, request).thenApply(DomainMappers::playerBadgeAssignment).thenApply(badge -> {
            playersById.synchronous().invalidate(playerId);
            return badge;
        });
    }

    public CompletableFuture<Void> deletePlayer(UUID playerId, Boolean hard) {
        return client.deletePlayer(playerId, hard).thenRun(() -> invalidate(playerId));
    }

    public CompletableFuture<Void> deleteRank(UUID playerId, String groupKey, String rankKey) {
        return client.deleteRank(playerId, groupKey, rankKey)
                .thenRun(() -> playersById.synchronous().invalidate(playerId));
    }

    public CompletableFuture<Void> deleteBadge(UUID playerId, int badgeId) {
        return client.deleteBadge(playerId, badgeId)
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
