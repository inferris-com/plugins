package com.inferris.common.service;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.inferris.common.domain.catalog.Badge;
import com.inferris.common.domain.catalog.Group;
import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.server.InferrisServer;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.rest.ApiCallExecutor;
import com.inferris.common.rest.generated.api.BadgesApi;
import com.inferris.common.rest.generated.api.GroupsApi;
import com.inferris.common.rest.generated.api.RanksApi;
import com.inferris.common.rest.generated.api.ServersApi;
import com.inferris.common.rest.generated.dto.ListBadges200Response;
import com.inferris.common.rest.generated.dto.ListGroups200Response;
import com.inferris.common.rest.generated.dto.ListRanks200Response;
import com.inferris.common.rest.generated.dto.ListServers200Response;
import com.inferris.common.rest.mapper.DomainMappers;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class CatalogService {
    private static final String ALL_GROUPS = "groups:all";
    private static final String STAFF_GROUPS = "groups:staff";
    private static final String ACTIVE_RANKS = "ranks:active";
    private static final String ALL_RANKS = "ranks:all";
    private static final String STAFF_RANKS = "ranks:staff";
    private static final String ACTIVE_BADGES = "badges:active";
    private static final String ALL_BADGES = "badges:all";
    private static final String ALL_SERVERS = "servers:all";

    private final GroupsApi groupsApi;
    private final RanksApi ranksApi;
    private final BadgesApi badgesApi;
    private final ServersApi serversApi;
    private final AsyncCache<String, List<Group>> groups;
    private final AsyncCache<String, List<Rank>> ranks;
    private final AsyncCache<String, List<Badge>> badges;
    private final AsyncCache<String, List<InferrisServer>> servers;

    public CatalogService(
            GroupsApi groupsApi,
            RanksApi ranksApi,
            BadgesApi badgesApi,
            ServersApi serversApi,
            CacheSettings cacheSettings
    ) {
        this.groupsApi = Objects.requireNonNull(groupsApi, "groupsApi");
        this.ranksApi = Objects.requireNonNull(ranksApi, "ranksApi");
        this.badgesApi = Objects.requireNonNull(badgesApi, "badgesApi");
        this.serversApi = Objects.requireNonNull(serversApi, "serversApi");
        Objects.requireNonNull(cacheSettings, "cacheSettings");
        this.groups = Caffeine.newBuilder().expireAfterWrite(cacheSettings.catalogTtl()).buildAsync();
        this.ranks = Caffeine.newBuilder().expireAfterWrite(cacheSettings.catalogTtl()).buildAsync();
        this.badges = Caffeine.newBuilder().expireAfterWrite(cacheSettings.catalogTtl()).buildAsync();
        this.servers = Caffeine.newBuilder().expireAfterWrite(cacheSettings.catalogTtl()).buildAsync();
    }

    public CompletableFuture<List<Group>> listGroups(boolean staffOnly) {
        return groups.get(staffOnly ? STAFF_GROUPS : ALL_GROUPS, (_key, _executor) ->
                ApiCallExecutor.list(groupsApi.listGroups(Boolean.toString(staffOnly)), ListGroups200Response::getData)
                        .thenApply(rows -> rows.stream().map(DomainMappers::group).toList()));
    }

    public CompletableFuture<List<Rank>> listActiveRanks() {
        return ranks.get(ACTIVE_RANKS, (_key, _executor) ->
                ApiCallExecutor.list(ranksApi.listRanks(null, null, "false"), ListRanks200Response::getData)
                        .thenApply(rows -> rows.stream().map(DomainMappers::rank).toList()));
    }

    public CompletableFuture<List<Rank>> listAllRanks() {
        return ranks.get(ALL_RANKS, (_key, _executor) ->
                ApiCallExecutor.list(ranksApi.listRanks(null, null, "true"), ListRanks200Response::getData)
                        .thenApply(rows -> rows.stream().map(DomainMappers::rank).toList()));
    }

    public CompletableFuture<List<Rank>> listStaffRanks() {
        return ranks.get(STAFF_RANKS, (_key, _executor) ->
                ApiCallExecutor.list(ranksApi.listRanks(null, "true", "false"), ListRanks200Response::getData)
                        .thenApply(rows -> rows.stream().map(DomainMappers::rank).toList()));
    }

    public CompletableFuture<EffectiveRanks> effectiveRanks(InferrisPlayer player) {
        return listGroups(false).thenCombine(listActiveRanks(), (groups, ranks) -> EffectiveRanks.resolve(player, groups, ranks));
    }

    public CompletableFuture<List<Badge>> listBadges(boolean includeInactive) {
        return badges.get(includeInactive ? ALL_BADGES : ACTIVE_BADGES, (_key, _executor) ->
                ApiCallExecutor.list(badgesApi.listBadges(Boolean.toString(includeInactive)), ListBadges200Response::getData)
                        .thenApply(rows -> rows.stream().map(DomainMappers::badge).toList()));
    }

    public CompletableFuture<List<InferrisServer>> listServers() {
        return servers.get(ALL_SERVERS, (_key, _executor) ->
                ApiCallExecutor.list(serversApi.listServers(), ListServers200Response::getData)
                        .thenApply(rows -> rows.stream().map(DomainMappers::server).toList()));
    }

    public CompletableFuture<Void> warm(boolean includeInactive) {
        List<CompletableFuture<?>> futures = new java.util.ArrayList<>();
        futures.add(listGroups(false));
        futures.add(listGroups(true));
        futures.add(listActiveRanks());
        futures.add(listStaffRanks());
        if (includeInactive) {
            futures.add(listAllRanks());
        }
        futures.add(listBadges(includeInactive));
        futures.add(listServers());
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    public void invalidateAll() {
        groups.synchronous().invalidateAll();
        ranks.synchronous().invalidateAll();
        badges.synchronous().invalidateAll();
        servers.synchronous().invalidateAll();
    }
}
