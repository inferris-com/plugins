package com.inferris.common.service;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.inferris.common.domain.server.InferrisServer;
import com.inferris.common.domain.server.ServerAccessPolicy;
import com.inferris.common.domain.server.ServerLockdown;
import com.inferris.common.rest.ApiCallExecutor;
import com.inferris.common.rest.InferrisApiException;
import com.inferris.common.rest.api.AuthorizedServerInstancesApi;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.generated.api.ServerInstancesApi;
import com.inferris.common.rest.generated.api.ServersApi;
import com.inferris.common.rest.generated.dto.CreateServer200Response;
import com.inferris.common.rest.generated.dto.CreateServerLockdownRequest;
import com.inferris.common.rest.generated.dto.CreateServerRequest;
import com.inferris.common.rest.generated.dto.GetServerAccessPolicy200Response;
import com.inferris.common.rest.generated.dto.GetServerLockdown200Response;
import com.inferris.common.rest.generated.dto.ListServers200Response;
import com.inferris.common.rest.generated.dto.LockdownResponse;
import com.inferris.common.rest.generated.dto.ReconcileServerInstancePresence200Response;
import com.inferris.common.rest.generated.dto.ReconcileServerInstancePresenceRequest;
import com.inferris.common.rest.generated.dto.RecordServerInstanceEvent201Response;
import com.inferris.common.rest.generated.dto.RecordServerInstanceMetrics201Response;
import com.inferris.common.rest.generated.dto.RecordServerInstanceMetricsRequest;
import com.inferris.common.rest.generated.dto.RefreshServerInstanceHeartbeat200Response;
import com.inferris.common.rest.generated.dto.RefreshServerInstanceHeartbeatRequest;
import com.inferris.common.rest.generated.dto.RegisterOrUpdateServerByStableNameRequest;
import com.inferris.common.rest.generated.dto.RegisterServerInstance201Response;
import com.inferris.common.rest.generated.dto.RegisterServerInstanceRequest;
import com.inferris.common.rest.generated.dto.ServerInstanceEventRequest;
import com.inferris.common.rest.generated.dto.ReplaceServerAccessPolicyRequest;
import com.inferris.common.rest.generated.dto.ServerInstanceEventResponse;
import com.inferris.common.rest.generated.dto.ServerInstanceHeartbeatResponse;
import com.inferris.common.rest.generated.dto.ServerInstanceMetricsResponse;
import com.inferris.common.rest.generated.dto.ServerInstancePresenceResponse;
import com.inferris.common.rest.generated.dto.UpdateServerLockdownRequest;
import com.inferris.common.rest.generated.dto.UpdateServerRequest;
import com.inferris.common.rest.mapper.DomainMappers;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class ServerService {
    private final ServersApi api;
    private final ServerInstancesApi serverInstancesApi;
    private final AuthorizedServerInstancesApi authorizedServerInstancesApi;
    private final Supplier<RegisterOrUpdateServerByStableNameRequest> serverRegistrationRequest;
    private final Consumer<InferrisServer> fallbackRegistrationCallback;
    private final AsyncCache<UUID, InferrisServer> serversById;
    private final AsyncCache<String, InferrisServer> serversByName;
    private final AsyncCache<UUID, ServerAccessPolicy> accessByServerId;
    private final AsyncCache<UUID, ServerLockdown> lockdownByServerId;
    private final AsyncCache<UUID, Optional<ServerLockdown>> activeLockdownByServerId;
    private final AsyncCache<String, Optional<ServerLockdown>> activeGlobalLockdown;

    public ServerService(
            ServersApi api,
            ServerInstancesApi serverInstancesApi,
            AuthorizedServerInstancesApi authorizedServerInstancesApi,
            CacheSettings cacheSettings
    ) {
        this(api, serverInstancesApi, authorizedServerInstancesApi, cacheSettings, null, _server -> {
        });
    }

    public ServerService(
            ServersApi api,
            ServerInstancesApi serverInstancesApi,
            AuthorizedServerInstancesApi authorizedServerInstancesApi,
            CacheSettings cacheSettings,
            Supplier<RegisterOrUpdateServerByStableNameRequest> serverRegistrationRequest,
            Consumer<InferrisServer> fallbackRegistrationCallback
    ) {
        this.api = Objects.requireNonNull(api, "api");
        this.serverInstancesApi = Objects.requireNonNull(serverInstancesApi, "serverInstancesApi");
        this.authorizedServerInstancesApi = Objects.requireNonNull(authorizedServerInstancesApi, "authorizedServerInstancesApi");
        this.serverRegistrationRequest = serverRegistrationRequest;
        this.fallbackRegistrationCallback = Objects.requireNonNull(fallbackRegistrationCallback, "fallbackRegistrationCallback");
        Objects.requireNonNull(cacheSettings, "cacheSettings");
        this.serversById = Caffeine.newBuilder().expireAfterWrite(cacheSettings.serverTtl()).buildAsync();
        this.serversByName = Caffeine.newBuilder().expireAfterWrite(cacheSettings.serverTtl()).buildAsync();
        this.accessByServerId = Caffeine.newBuilder().expireAfterWrite(cacheSettings.serverTtl()).buildAsync();
        this.lockdownByServerId = Caffeine.newBuilder().expireAfterWrite(cacheSettings.serverTtl()).buildAsync();
        this.activeLockdownByServerId = Caffeine.newBuilder().expireAfterWrite(cacheSettings.serverTtl()).buildAsync();
        this.activeGlobalLockdown = Caffeine.newBuilder().expireAfterWrite(cacheSettings.serverTtl()).buildAsync();
    }

    public CompletableFuture<InferrisServer> createServer(CreateServerRequest request) {
        return ApiCallExecutor.data(api.createServer(request), CreateServer200Response::getData).thenApply(DomainMappers::server).thenApply(server -> {
            cache(server);
            return server;
        });
    }

    public CompletableFuture<InferrisServer> registerServer(RegisterOrUpdateServerByStableNameRequest request) {
        return ApiCallExecutor.data(api.registerOrUpdateServerByStableName(request), CreateServer200Response::getData).thenApply(DomainMappers::server).thenApply(server -> {
            cache(server);
            return server;
        });
    }

    public CompletableFuture<List<InferrisServer>> listServers() {
        return ApiCallExecutor.list(api.listServers(), ListServers200Response::getData).thenApply(rows -> rows.stream().map(DomainMappers::server).toList()).thenApply(servers -> {
            servers.forEach(this::cache);
            return servers;
        });
    }

    public CompletableFuture<InferrisServer> getServer(UUID serverId) {
        return serversById.get(
                serverId,
                (_key, _executor) -> ApiCallExecutor.data(api.getServer(serverId.toString()), CreateServer200Response::getData).thenApply(DomainMappers::server)
        );
    }

    public CompletableFuture<InferrisServer> getServerByName(String serverName) {
        return serversByName.get(
                        serverName,
                        (_key, _executor) -> getServerByNameOrRegister(serverName)
                )
                .thenApply(server -> {
                    cache(server);
                    return server;
                });
    }

    public CompletableFuture<InferrisServer> updateServer(UUID serverId, UpdateServerRequest request) {
        return ApiCallExecutor.data(api.updateServer(serverId.toString(), request), CreateServer200Response::getData).thenApply(DomainMappers::server).thenApply(server -> {
            cache(server);
            return server;
        });
    }

    public CompletableFuture<Void> deleteServer(UUID serverId) {
        return ApiCallExecutor.empty(api.deleteServer(serverId.toString())).thenRun(() -> invalidate(serverId));
    }

    public CompletableFuture<ServerAccessPolicy> getAccess(UUID serverId) {
        return accessByServerId.get(
                serverId,
                (_key, _executor) -> ApiCallExecutor.data(api.getServerAccessPolicy(serverId.toString()), GetServerAccessPolicy200Response::getData).thenApply(DomainMappers::access)
        );
    }

    public CompletableFuture<ServerAccessPolicy> replaceAccess(UUID serverId, ReplaceServerAccessPolicyRequest request) {
        return ApiCallExecutor.data(api.replaceServerAccessPolicy(serverId.toString(), request), GetServerAccessPolicy200Response::getData).thenApply(DomainMappers::access).thenApply(access -> {
            accessByServerId.put(serverId, CompletableFuture.completedFuture(access));
            return access;
        });
    }

    public CompletableFuture<Void> deleteAccess(UUID serverId) {
        return ApiCallExecutor.empty(api.deleteServerAccessPolicy(serverId.toString()))
                .thenRun(() -> accessByServerId.synchronous().invalidate(serverId));
    }

    public CompletableFuture<ServerLockdown> getLockdown(UUID serverId) {
        return lockdownByServerId.get(
                serverId,
                (_key, _executor) -> ApiCallExecutor.data(api.getServerLockdown(serverId.toString()), GetServerLockdown200Response::getData).thenApply(DomainMappers::lockdown)
        );
    }

    public CompletableFuture<Optional<ServerLockdown>> getActiveLockdown(UUID serverId) {
        return activeLockdownByServerId.get(
                serverId,
                (_key, _executor) -> activeLockdown(api.getServerLockdown(serverId.toString()))
        );
    }

    public CompletableFuture<Optional<ServerLockdown>> getActiveGlobalLockdown() {
        return activeGlobalLockdown.get(
                "active",
                (_key, _executor) -> activeLockdown(api.getActiveGlobalServerLockdown())
        );
    }

    public CompletableFuture<ServerLockdown> createLockdown(
            ActorCredential credential,
            UUID serverId,
            CreateServerLockdownRequest request
    ) {
        Objects.requireNonNull(credential, "credential");
        return ApiCallExecutor.data(api.createServerLockdown(serverId.toString(), request), GetServerLockdown200Response::getData).thenApply(DomainMappers::lockdown).thenApply(lockdown -> {
            lockdownByServerId.put(serverId, CompletableFuture.completedFuture(lockdown));
            return lockdown;
        });
    }

    public CompletableFuture<ServerInstanceSession> registerServerInstance(
            UUID serverId,
            String bootId,
            Integer runtimePort,
            String version,
            int heartbeatIntervalMs
    ) {
        RegisterServerInstanceRequest request = new RegisterServerInstanceRequest()
                .serverId(serverId.toString())
                .bootId(bootId)
                .runtimePort(runtimePort)
                .version(version)
                .heartbeatIntervalMs(heartbeatIntervalMs);
        return ApiCallExecutor.data(serverInstancesApi.registerServerInstance(request), RegisterServerInstance201Response::getData)
                .thenApply(response -> new ServerInstanceSession(UUID.fromString(response.getId()), response.getToken()))
                .exceptionallyCompose(exception -> {
                    if (!canRecreateConfiguredServer(exception)) {
                        return CompletableFuture.failedFuture(exception);
                    }

                    return recreateConfiguredServer(serverId)
                            .thenCompose(server -> ApiCallExecutor.data(
                                    serverInstancesApi.registerServerInstance(request.serverId(server.id().toString())),
                                    RegisterServerInstance201Response::getData
                            ))
                            .thenApply(response -> new ServerInstanceSession(UUID.fromString(response.getId()), response.getToken()));
                });
    }

    public CompletableFuture<ServerInstanceHeartbeatResponse> heartbeatServerInstance(
            ServerInstanceSession session,
            RefreshServerInstanceHeartbeatRequest request
    ) {
        Objects.requireNonNull(session, "session");
        return ApiCallExecutor.data(
                authorizedServerInstancesApi.refreshServerInstanceHeartbeat(
                        session.authorizationHeader(),
                        session.id().toString(),
                        request
                ),
                RefreshServerInstanceHeartbeat200Response::getData
        );
    }

    public CompletableFuture<ServerInstanceMetricsResponse> recordServerInstanceMetrics(
            ServerInstanceSession session,
            RecordServerInstanceMetricsRequest request
    ) {
        Objects.requireNonNull(session, "session");
        return ApiCallExecutor.data(
                authorizedServerInstancesApi.recordServerInstanceMetrics(
                        session.authorizationHeader(),
                        session.id().toString(),
                        request
                ),
                RecordServerInstanceMetrics201Response::getData
        );
    }

    public CompletableFuture<ServerInstancePresenceResponse> reconcileServerInstancePresence(
            ServerInstanceSession session,
            ReconcileServerInstancePresenceRequest request
    ) {
        Objects.requireNonNull(session, "session");
        return ApiCallExecutor.data(
                authorizedServerInstancesApi.reconcileServerInstancePresence(
                        session.authorizationHeader(),
                        session.id().toString(),
                        request
                ),
                ReconcileServerInstancePresence200Response::getData
        );
    }

    public CompletableFuture<ServerInstanceEventResponse> recordServerInstanceEvent(
            ServerInstanceSession session,
            ServerInstanceEventRequest request
    ) {
        Objects.requireNonNull(session, "session");
        return ApiCallExecutor.data(
                authorizedServerInstancesApi.recordServerInstanceEvent(
                        session.authorizationHeader(),
                        session.id().toString(),
                        request
                ),
                RecordServerInstanceEvent201Response::getData
        );
    }

    public CompletableFuture<ServerLockdown> updateLockdown(UUID serverId, UpdateServerLockdownRequest request) {
        return ApiCallExecutor.data(api.updateServerLockdown(serverId.toString(), request), GetServerLockdown200Response::getData).thenApply(DomainMappers::lockdown).thenApply(lockdown -> {
            lockdownByServerId.put(serverId, CompletableFuture.completedFuture(lockdown));
            return lockdown;
        });
    }

    public CompletableFuture<Void> deleteLockdown(UUID serverId) {
        return ApiCallExecutor.empty(api.deleteServerLockdown(serverId.toString()))
                .thenRun(() -> lockdownByServerId.synchronous().invalidate(serverId));
    }

    public void invalidate(UUID serverId) {
        serversById.synchronous().invalidate(serverId);
        accessByServerId.synchronous().invalidate(serverId);
        lockdownByServerId.synchronous().invalidate(serverId);
        activeLockdownByServerId.synchronous().invalidate(serverId);
    }

    public void invalidateAll() {
        serversById.synchronous().invalidateAll();
        serversByName.synchronous().invalidateAll();
        accessByServerId.synchronous().invalidateAll();
        lockdownByServerId.synchronous().invalidateAll();
        activeLockdownByServerId.synchronous().invalidateAll();
        activeGlobalLockdown.synchronous().invalidateAll();
    }

    private CompletableFuture<InferrisServer> getServerByNameOrRegister(String serverName) {
        return ApiCallExecutor.data(api.getServerByStableName(serverName), CreateServer200Response::getData)
                .thenApply(DomainMappers::server)
                .exceptionallyCompose(exception -> {
                    if (!canRecreateConfiguredServer(exception)) {
                        return CompletableFuture.failedFuture(exception);
                    }

                    RegisterOrUpdateServerByStableNameRequest request = configuredServerRegistrationRequest();
                    if (!serverName.equals(request.getName())) {
                        return CompletableFuture.failedFuture(exception);
                    }

                    return registerConfiguredServer(request);
                });
    }

    private CompletableFuture<InferrisServer> recreateConfiguredServer(UUID staleServerId) {
        invalidate(staleServerId);
        return registerConfiguredServer(configuredServerRegistrationRequest())
                .thenApply(server -> {
                    cache(server);
                    return server;
                });
    }

    private CompletableFuture<InferrisServer> registerConfiguredServer(RegisterOrUpdateServerByStableNameRequest request) {
        return ApiCallExecutor.data(api.registerOrUpdateServerByStableName(request), CreateServer200Response::getData)
                .thenApply(DomainMappers::server)
                .thenApply(server -> {
                    fallbackRegistrationCallback.accept(server);
                    return server;
                });
    }

    private RegisterOrUpdateServerByStableNameRequest configuredServerRegistrationRequest() {
        return Objects.requireNonNull(
                serverRegistrationRequest.get(),
                "serverRegistrationRequest returned null"
        );
    }

    private boolean canRecreateConfiguredServer(Throwable exception) {
        return serverRegistrationRequest != null && isNotFound(exception);
    }

    private void cache(InferrisServer server) {
        serversById.put(server.id(), CompletableFuture.completedFuture(server));
        serversByName.put(server.name(), CompletableFuture.completedFuture(server));
    }

    private CompletableFuture<Optional<ServerLockdown>> activeLockdown(retrofit2.Call<GetServerLockdown200Response> call) {
        return ApiCallExecutor.data(call, GetServerLockdown200Response::getData)
                .thenApply(DomainMappers::lockdown)
                .thenApply(Optional::of)
                .exceptionally(exception -> {
                    if (isNotFound(exception)) {
                        return Optional.empty();
                    }
                    throw new java.util.concurrent.CompletionException(exception);
                });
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
