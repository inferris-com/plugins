package com.inferris.common.service;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.inferris.common.domain.permission.PermissionNode;
import com.inferris.common.domain.permission.PermissionRule;
import com.inferris.common.rest.ApiCallExecutor;
import com.inferris.common.rest.generated.api.PermissionsApi;
import com.inferris.common.rest.generated.dto.CreatePermissionNode201Response;
import com.inferris.common.rest.generated.dto.CreatePermissionNodeRequest;
import com.inferris.common.rest.generated.dto.GetPermissionRule200Response;
import com.inferris.common.rest.generated.dto.ListPermissionNodes200Response;
import com.inferris.common.rest.generated.dto.ListPermissionRules200Response;
import com.inferris.common.rest.generated.dto.ReplacePermissionRuleRequest;
import com.inferris.common.rest.mapper.DomainMappers;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class PermissionService {
    private final PermissionsApi api;
    private final AsyncCache<String, PermissionNode> permissionsByKey;
    private final AsyncCache<String, List<PermissionRule>> rulesByPermissionKey;

    public PermissionService(PermissionsApi api, CacheSettings cacheSettings) {
        this.api = Objects.requireNonNull(api, "api");
        Objects.requireNonNull(cacheSettings, "cacheSettings");
        this.permissionsByKey = Caffeine.newBuilder().expireAfterWrite(cacheSettings.permissionTtl()).buildAsync();
        this.rulesByPermissionKey = Caffeine.newBuilder().expireAfterWrite(cacheSettings.permissionTtl()).buildAsync();
    }

    public CompletableFuture<List<PermissionNode>> listPermissions(Boolean includeInactive, String category) {
        return ApiCallExecutor.list(api.listPermissionNodes(includeInactive == null ? null : includeInactive.toString(), category), ListPermissionNodes200Response::getData)
                .thenApply(rows -> rows.stream().map(DomainMappers::permissionNode).toList())
                .thenApply(permissions -> {
                    permissions.forEach(permission -> permissionsByKey.put(
                            permission.key(),
                            CompletableFuture.completedFuture(permission)
                    ));
                    return permissions;
                });
    }

    public CompletableFuture<PermissionNode> getPermission(String permissionKey) {
        return permissionsByKey.get(
                permissionKey,
                (_key, _executor) -> ApiCallExecutor.data(api.getPermissionNode(permissionKey), CreatePermissionNode201Response::getData)
                        .thenApply(DomainMappers::permissionNode)
        );
    }

    public CompletableFuture<List<PermissionRule>> listRules(String permissionKey) {
        return rulesByPermissionKey.get(
                permissionKey,
                (_key, _executor) -> ApiCallExecutor.list(api.listPermissionRules(permissionKey), ListPermissionRules200Response::getData)
                        .thenApply(rows -> rows.stream().map(DomainMappers::permissionRule).toList())
        );
    }

    public CompletableFuture<PermissionNode> createPermission(CreatePermissionNodeRequest request) {
        return ApiCallExecutor.data(api.createPermissionNode(request), CreatePermissionNode201Response::getData)
                .thenApply(DomainMappers::permissionNode)
                .thenApply(permission -> {
                    permissionsByKey.put(permission.key(), CompletableFuture.completedFuture(permission));
                    return permission;
                });
    }

    public CompletableFuture<PermissionRule> replaceRule(
            String permissionKey,
            String minRankKey,
            ReplacePermissionRuleRequest request
    ) {
        return ApiCallExecutor.data(api.replacePermissionRule(permissionKey, minRankKey, request), GetPermissionRule200Response::getData)
                .thenApply(DomainMappers::permissionRule)
                .thenApply(rule -> {
                    rulesByPermissionKey.synchronous().invalidate(permissionKey);
                    return rule;
                });
    }

    public CompletableFuture<Void> warm(boolean includeInactive, List<String> permissionKeys) {
        Objects.requireNonNull(permissionKeys, "permissionKeys");

        return listPermissions(includeInactive, null).thenCompose(permissions -> {
            List<CompletableFuture<List<PermissionRule>>> futures = permissions.stream()
                    .filter(permission -> permissionKeys.isEmpty()
                            || matchesAnyPermissionKey(permission.key(), permissionKeys))
                    .map(permission -> listRules(permission.key()))
                    .toList();
            return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
        });
    }

    private boolean matchesAnyPermissionKey(String permissionKey, List<String> configuredKeys) {
        for (String configuredKey : configuredKeys) {
            if (matchesPermissionKey(permissionKey, configuredKey)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesPermissionKey(String permissionKey, String configuredKey) {
        if (configuredKey.endsWith("*")) {
            return permissionKey.startsWith(configuredKey.substring(0, configuredKey.length() - 1));
        }
        return permissionKey.equals(configuredKey);
    }

    public void invalidate(String permissionKey) {
        permissionsByKey.synchronous().invalidate(permissionKey);
        rulesByPermissionKey.synchronous().invalidate(permissionKey);
    }

    public void invalidateAll() {
        permissionsByKey.synchronous().invalidateAll();
        rulesByPermissionKey.synchronous().invalidateAll();
    }
}
