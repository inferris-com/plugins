package com.inferris.common.service;

import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerFlagDefinition;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class StaffAuthorizationService {
    public static final String STAFF_FLAG_KEY = "STAFF";

    private final CatalogService catalog;
    private final PlayerService players;

    public StaffAuthorizationService(CatalogService catalog, PlayerService players) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.players = Objects.requireNonNull(players, "players");
    }

    public CompletableFuture<Boolean> isStaffAuthorized(InferrisPlayer player) {
        Objects.requireNonNull(player, "player");

        CompletableFuture<List<Rank>> ranksFuture = catalog.listStaffRanks();
        CompletableFuture<List<PlayerFlagDefinition>> flagsFuture = players.listFlagDefinitions(false);

        return ranksFuture.thenCombine(flagsFuture, (staffRanks, flagDefinitions) ->
                hasStaffRank(player, staffRanks) && hasStaffFlag(player, flagDefinitions)
        );
    }

    public static boolean hasStaffRank(
            InferrisPlayer player,
            List<Rank> staffRanks
    ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(staffRanks, "staffRanks");

        Set<String> staffRankKeys = staffRanks.stream()
                .map(rank -> rank.groupKey() + ":" + rank.key())
                .collect(java.util.stream.Collectors.toUnmodifiableSet());

        return player.rankAssignments() != null && player.rankAssignments().stream()
                .map(rank -> rank.groupKey() + ":" + rank.rankKey())
                .anyMatch(staffRankKeys::contains);
    }

    public static boolean hasStaffFlag(
            InferrisPlayer player,
            List<PlayerFlagDefinition> flagDefinitions
    ) {
        Objects.requireNonNull(player, "player");
        return PlayerFlagDecoder.enabledFlagKeys(player.flags(), flagDefinitions).contains(STAFF_FLAG_KEY);
    }
}
