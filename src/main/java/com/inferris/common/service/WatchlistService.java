package com.inferris.common.service;

import com.inferris.common.domain.watchlist.WatchlistEntry;
import com.inferris.common.rest.client.WatchlistClient;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.dto.watchlist.WatchlistDto;
import com.inferris.common.rest.mapper.DomainMappers;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class WatchlistService {
    private final WatchlistClient client;

    public WatchlistService(WatchlistClient client) {
        this.client = Objects.requireNonNull(client, "client");
    }

    public CompletableFuture<List<WatchlistEntry>> listEntries(Map<String, String> query) {
        return client.listEntries(query).thenApply(rows -> rows.stream().map(DomainMappers::watchlistEntry).toList());
    }

    public CompletableFuture<WatchlistEntry> getActiveEntryByActor(UUID actorId) {
        return client.getActiveEntry(Map.of("subjectActorId", actorId.toString())).thenApply(DomainMappers::watchlistEntry);
    }

    public CompletableFuture<WatchlistEntry> getActiveEntryByPlayer(UUID playerId) {
        return client.getActiveEntry(Map.of("subjectPlayerId", playerId.toString())).thenApply(DomainMappers::watchlistEntry);
    }

    public CompletableFuture<WatchlistEntry> addEntry(
            ActorCredential credential,
            WatchlistDto.AddWatchlistEntryRequest request
    ) {
        return client.addEntry(credential, request).thenApply(DomainMappers::watchlistEntry);
    }

    public CompletableFuture<WatchlistEntry> clearEntry(
            ActorCredential credential,
            WatchlistDto.ClearWatchlistEntryRequest request
    ) {
        return client.clearEntry(credential, request).thenApply(DomainMappers::watchlistEntry);
    }
}
