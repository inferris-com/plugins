package com.inferris.common.rest.client;

import com.inferris.common.rest.api.WatchlistApi;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.dto.watchlist.WatchlistDto;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class WatchlistClient {
    private final WatchlistApi api;

    public WatchlistClient(WatchlistApi api) {
        this.api = Objects.requireNonNull(api, "api");
    }

    public CompletableFuture<List<WatchlistDto.WatchlistEntryResponse>> listEntries(Map<String, String> query) {
        return ApiCallExecutor.list(api.listEntries(query));
    }

    public CompletableFuture<WatchlistDto.WatchlistEntryResponse> getActiveEntry(Map<String, String> query) {
        return ApiCallExecutor.data(api.getActiveEntry(query));
    }

    public CompletableFuture<WatchlistDto.WatchlistEntryResponse> addEntry(
            ActorCredential credential,
            WatchlistDto.AddWatchlistEntryRequest request
    ) {
        return ApiCallExecutor.data(api.addEntry(
                credential.authorizationHeader(),
                request
        ));
    }

    public CompletableFuture<WatchlistDto.WatchlistEntryResponse> clearEntry(
            ActorCredential credential,
            WatchlistDto.ClearWatchlistEntryRequest request
    ) {
        return ApiCallExecutor.data(api.clearEntry(
                credential.authorizationHeader(),
                request
        ));
    }
}
