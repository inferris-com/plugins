package com.inferris.common.service;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.inferris.common.domain.server.InferrisServer;
import com.inferris.common.domain.server.ServerAccessPolicy;
import com.inferris.common.domain.server.ServerLockdown;
import com.inferris.common.rest.client.ServerClient;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.dto.server.ServerDto;
import com.inferris.common.rest.mapper.DomainMappers;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ServerService {
    private final ServerClient client;
    private final AsyncCache<UUID, InferrisServer> serversById;
    private final AsyncCache<String, InferrisServer> serversByName;
    private final AsyncCache<UUID, ServerAccessPolicy> accessByServerId;
    private final AsyncCache<UUID, ServerLockdown> lockdownByServerId;
    private final AsyncCache<UUID, Optional<ServerLockdown>> activeLockdownByServerId;
    private final AsyncCache<String, Optional<ServerLockdown>> activeGlobalLockdown;

    public ServerService(ServerClient client, CacheSettings cacheSettings) {
        this.client = Objects.requireNonNull(client, "client");
        Objects.requireNonNull(cacheSettings, "cacheSettings");
        this.serversById = Caffeine.newBuilder().expireAfterWrite(cacheSettings.serverTtl()).buildAsync();
        this.serversByName = Caffeine.newBuilder().expireAfterWrite(cacheSettings.serverTtl()).buildAsync();
        this.accessByServerId = Caffeine.newBuilder().expireAfterWrite(cacheSettings.serverTtl()).buildAsync();
        this.lockdownByServerId = Caffeine.newBuilder().expireAfterWrite(cacheSettings.serverTtl()).buildAsync();
        this.activeLockdownByServerId = Caffeine.newBuilder().expireAfterWrite(cacheSettings.serverTtl()).buildAsync();
        this.activeGlobalLockdown = Caffeine.newBuilder().expireAfterWrite(cacheSettings.serverTtl()).buildAsync();
    }

    public CompletableFuture<InferrisServer> createServer(ServerDto.CreateServerRequest request) {
        return client.createServer(request).thenApply(DomainMappers::server).thenApply(server -> {
            cache(server);
            return server;
        });
    }

    public CompletableFuture<InferrisServer> registerServer(ServerDto.CreateServerRequest request) {
        return client.registerServer(request).thenApply(DomainMappers::server).thenApply(server -> {
            cache(server);
            return server;
        });
    }

    public CompletableFuture<List<InferrisServer>> listServers() {
        return client.listServers().thenApply(rows -> rows.stream().map(DomainMappers::server).toList()).thenApply(servers -> {
            servers.forEach(this::cache);
            return servers;
        });
    }

    public CompletableFuture<InferrisServer> getServer(UUID serverId) {
        return serversById.get(
                serverId,
                (_key, _executor) -> client.getServer(serverId).thenApply(DomainMappers::server)
        );
    }

    public CompletableFuture<InferrisServer> getServerByName(String serverName) {
        return serversByName.get(
                        serverName,
                        (_key, _executor) -> client.getServerByName(serverName).thenApply(DomainMappers::server)
                )
                .thenApply(server -> {
                    cache(server);
                    return server;
                });
    }

    public CompletableFuture<InferrisServer> updateServer(UUID serverId, ServerDto.UpdateServerRequest request) {
        return client.updateServer(serverId, request).thenApply(DomainMappers::server).thenApply(server -> {
            cache(server);
            return server;
        });
    }

    public CompletableFuture<Void> deleteServer(UUID serverId) {
        return client.deleteServer(serverId).thenRun(() -> invalidate(serverId));
    }

    public CompletableFuture<ServerAccessPolicy> getAccess(UUID serverId) {
        return accessByServerId.get(
                serverId,
                (_key, _executor) -> client.getAccess(serverId).thenApply(DomainMappers::access)
        );
    }

    public CompletableFuture<ServerAccessPolicy> replaceAccess(UUID serverId, ServerDto.ReplaceAccessRequest request) {
        return client.replaceAccess(serverId, request).thenApply(DomainMappers::access).thenApply(access -> {
            accessByServerId.put(serverId, CompletableFuture.completedFuture(access));
            return access;
        });
    }

    public CompletableFuture<Void> deleteAccess(UUID serverId) {
        return client.deleteAccess(serverId)
                .thenRun(() -> accessByServerId.synchronous().invalidate(serverId));
    }

    public CompletableFuture<ServerLockdown> getLockdown(UUID serverId) {
        return lockdownByServerId.get(
                serverId,
                (_key, _executor) -> client.getLockdown(serverId).thenApply(DomainMappers::lockdown)
        );
    }

    public CompletableFuture<Optional<ServerLockdown>> getActiveLockdown(UUID serverId) {
        return activeLockdownByServerId.get(
                serverId,
                (_key, _executor) -> client.getActiveLockdown(serverId)
                        .thenApply(optional -> optional.map(DomainMappers::lockdown))
        );
    }

    public CompletableFuture<Optional<ServerLockdown>> getActiveGlobalLockdown() {
        return activeGlobalLockdown.get(
                "active",
                (_key, _executor) -> client.getActiveGlobalLockdown()
                        .thenApply(optional -> optional.map(DomainMappers::lockdown))
        );
    }

    public CompletableFuture<ServerLockdown> createLockdown(
            ActorCredential credential,
            UUID serverId,
            ServerDto.CreateLockdownRequest request
    ) {
        return client.createLockdown(credential, serverId, request).thenApply(DomainMappers::lockdown).thenApply(lockdown -> {
            lockdownByServerId.put(serverId, CompletableFuture.completedFuture(lockdown));
            return lockdown;
        });
    }

    public CompletableFuture<ServerDto.PlayerSessionResponse> startPlayerSession(
            UUID serverId,
            ServerDto.CreatePlayerSessionRequest request
    ) {
        return client.startPlayerSession(serverId, request);
    }

    public CompletableFuture<Void> endPlayerSession(UUID serverId, UUID mojangId) {
        return client.endPlayerSession(serverId, mojangId);
    }

    public CompletableFuture<ServerDto.ServerHeartbeatResponse> heartbeat(
            UUID serverId,
            ServerDto.ServerHeartbeatRequest request
    ) {
        return client.heartbeat(serverId, request);
    }

    public CompletableFuture<ServerLockdown> updateLockdown(UUID serverId, ServerDto.UpdateLockdownRequest request) {
        return client.updateLockdown(serverId, request).thenApply(DomainMappers::lockdown).thenApply(lockdown -> {
            lockdownByServerId.put(serverId, CompletableFuture.completedFuture(lockdown));
            return lockdown;
        });
    }

    public CompletableFuture<Void> deleteLockdown(UUID serverId) {
        return client.deleteLockdown(serverId)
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

    private void cache(InferrisServer server) {
        serversById.put(server.id(), CompletableFuture.completedFuture(server));
        serversByName.put(server.name(), CompletableFuture.completedFuture(server));
    }
}
