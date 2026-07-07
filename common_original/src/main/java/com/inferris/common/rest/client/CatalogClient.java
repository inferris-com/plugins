package com.inferris.common.rest.client;

import com.inferris.common.rest.api.CatalogApi;
import com.inferris.common.rest.dto.catalog.CatalogDto;
import com.inferris.common.rest.dto.server.ServerDto;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class CatalogClient {
    private final CatalogApi api;

    public CatalogClient(CatalogApi api) {
        this.api = Objects.requireNonNull(api, "api");
    }

    public CompletableFuture<List<CatalogDto.GroupResponse>> listGroups(Boolean staffOnly) {
        return ApiCallExecutor.list(api.listGroups(staffOnly));
    }

    public CompletableFuture<List<CatalogDto.RankResponse>> listRanks(String groupKey, Boolean staffOnly, Boolean includeInactive) {
        return ApiCallExecutor.list(api.listRanks(groupKey, staffOnly, includeInactive));
    }

    public CompletableFuture<List<CatalogDto.BadgeResponse>> listBadges(Boolean includeInactive) {
        return ApiCallExecutor.list(api.listBadges(includeInactive));
    }

    public CompletableFuture<List<ServerDto.ServerResponse>> listServers() {
        return ApiCallExecutor.list(api.listServers());
    }
}
