package com.inferris.common.rest.client;

import com.inferris.common.rest.api.PermissionApi;
import com.inferris.common.rest.dto.permission.PermissionDto;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class PermissionClient {
    private final PermissionApi api;

    public PermissionClient(PermissionApi api) {
        this.api = Objects.requireNonNull(api, "api");
    }

    public CompletableFuture<List<PermissionDto.PermissionNodeResponse>> listPermissions(Boolean includeInactive, String category) {
        return ApiCallExecutor.list(api.listPermissions(includeInactive, category));
    }

    public CompletableFuture<PermissionDto.PermissionNodeResponse> getPermission(String permissionKey) {
        return ApiCallExecutor.data(api.getPermission(permissionKey));
    }

    public CompletableFuture<List<PermissionDto.PermissionRuleResponse>> listRules(String permissionKey) {
        return ApiCallExecutor.list(api.listRules(permissionKey));
    }

    public CompletableFuture<PermissionDto.PermissionRuleResponse> getRule(String permissionKey, String minRankKey) {
        return ApiCallExecutor.data(api.getRule(permissionKey, minRankKey));
    }

    public CompletableFuture<PermissionDto.PermissionNodeResponse> createPermission(PermissionDto.CreatePermissionNodeRequest request) {
        return ApiCallExecutor.data(api.createPermission(request));
    }

    public CompletableFuture<PermissionDto.PermissionRuleResponse> replaceRule(
            String permissionKey,
            String minRankKey,
            PermissionDto.ReplacePermissionRuleRequest request
    ) {
        return ApiCallExecutor.data(api.replaceRule(permissionKey, minRankKey, request));
    }
}
