package com.inferris.common.rest.client;

import com.inferris.common.rest.api.ServerApi;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.dto.server.ServerDto;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ServerClient {
    private final ServerApi api;

    public ServerClient(ServerApi api) {
        this.api = Objects.requireNonNull(api, "api");
    }

    public CompletableFuture<List<ServerDto.ServerResponse>> listServers() {
        return ApiCallExecutor.list(api.listServers());
    }

    public CompletableFuture<ServerDto.ServerResponse> createServer(ServerDto.CreateServerRequest request) {
        return ApiCallExecutor.data(api.createServer(request));
    }

    public CompletableFuture<ServerDto.ServerResponse> registerServer(ServerDto.CreateServerRequest request) {
        return ApiCallExecutor.data(api.registerServer(request));
    }

    public CompletableFuture<ServerDto.ServerResponse> getServer(UUID serverId) {
        return ApiCallExecutor.data(api.getServer(serverId));
    }

    public CompletableFuture<ServerDto.ServerResponse> getServerByName(String serverName) {
        return ApiCallExecutor.data(api.getServerByName(serverName));
    }

    public CompletableFuture<ServerDto.ServerResponse> updateServer(UUID serverId, ServerDto.UpdateServerRequest request) {
        return ApiCallExecutor.data(api.updateServer(serverId, request));
    }

    public CompletableFuture<Void> deleteServer(UUID serverId) {
        return ApiCallExecutor.empty(api.deleteServer(serverId));
    }

    public CompletableFuture<ServerDto.AccessResponse> getAccess(UUID serverId) {
        return ApiCallExecutor.data(api.getAccess(serverId));
    }

    public CompletableFuture<ServerDto.AccessResponse> replaceAccess(UUID serverId, ServerDto.ReplaceAccessRequest request) {
        return ApiCallExecutor.data(api.replaceAccess(serverId, request));
    }

    public CompletableFuture<Void> deleteAccess(UUID serverId) {
        return ApiCallExecutor.empty(api.deleteAccess(serverId));
    }

    public CompletableFuture<ServerDto.LockdownResponse> getLockdown(UUID serverId) {
        return ApiCallExecutor.data(api.getLockdown(serverId));
    }

    public CompletableFuture<Optional<ServerDto.LockdownResponse>> getActiveLockdown(UUID serverId) {
        return ApiCallExecutor.data(api.getLockdown(serverId))
                .thenApply(Optional::of)
                .exceptionally(exception -> {
                    if (isNotFound(exception)) {
                        return Optional.empty();
                    }
                    throw new java.util.concurrent.CompletionException(exception);
                });
    }

    public CompletableFuture<Optional<ServerDto.LockdownResponse>> getActiveGlobalLockdown() {
        return ApiCallExecutor.data(api.getActiveGlobalLockdown())
                .thenApply(Optional::of)
                .exceptionally(exception -> {
                    if (isNotFound(exception)) {
                        return Optional.empty();
                    }
                    throw new java.util.concurrent.CompletionException(exception);
                });
    }

    public CompletableFuture<ServerDto.LockdownResponse> createLockdown(
            ActorCredential credential,
            UUID serverId,
            ServerDto.CreateLockdownRequest request
    ) {
        return ApiCallExecutor.data(api.createLockdown(
                credential.authorizationHeader(),
                serverId,
                request
        ));
    }

    public CompletableFuture<ServerDto.PlayerSessionResponse> startPlayerSession(
            UUID serverId,
            ServerDto.CreatePlayerSessionRequest request
    ) {
        return ApiCallExecutor.data(api.startPlayerSession(serverId, request));
    }

    public CompletableFuture<Void> endPlayerSession(UUID serverId, UUID mojangId) {
        return ApiCallExecutor.empty(api.endPlayerSession(serverId, mojangId));
    }

    public CompletableFuture<ServerDto.ServerHeartbeatResponse> heartbeat(
            UUID serverId,
            ServerDto.ServerHeartbeatRequest request
    ) {
        return ApiCallExecutor.data(api.heartbeat(serverId, request));
    }

    public CompletableFuture<ServerDto.LockdownResponse> updateLockdown(UUID serverId, ServerDto.UpdateLockdownRequest request) {
        return ApiCallExecutor.data(api.updateLockdown(serverId, request));
    }

    public CompletableFuture<Void> deleteLockdown(UUID serverId) {
        return ApiCallExecutor.empty(api.deleteLockdown(serverId));
    }

    private boolean isNotFound(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof InferrisApiException apiException && apiException.statusCode() == 404) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
