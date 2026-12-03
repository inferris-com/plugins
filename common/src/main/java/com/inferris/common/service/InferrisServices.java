package com.inferris.common.service;

import com.inferris.common.rest.InferrisRestClient;
import com.inferris.common.domain.server.InferrisServer;
import com.inferris.common.rest.generated.dto.RegisterOrUpdateServerByStableNameRequest;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class InferrisServices {
    private final ActorService actors;
    private final CatalogService catalog;
    private final PermissionService permissions;
    private final PlayerService players;
    private final ServerService servers;
    private final PunishmentService punishments;
    private final ChatMessageService chatMessages;
    private final ReportService reports;

    public InferrisServices(
            ActorService actors,
            CatalogService catalog,
            PermissionService permissions,
            PlayerService players,
            ServerService servers,
            PunishmentService punishments,
            ChatMessageService chatMessages,
            ReportService reports
    ) {
        this.actors = Objects.requireNonNull(actors, "actors");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.players = Objects.requireNonNull(players, "players");
        this.servers = Objects.requireNonNull(servers, "servers");
        this.punishments = Objects.requireNonNull(punishments, "punishments");
        this.chatMessages = Objects.requireNonNull(chatMessages, "chatMessages");
        this.reports = Objects.requireNonNull(reports, "reports");
    }

    public static InferrisServices create(InferrisRestClient restClient) {
        return create(restClient, CacheSettings.defaults());
    }

    public static InferrisServices create(InferrisRestClient restClient, CacheSettings cacheSettings) {
        return create(restClient, cacheSettings, null, _server -> {
        });
    }

    public static InferrisServices create(
            InferrisRestClient restClient,
            CacheSettings cacheSettings,
            Supplier<RegisterOrUpdateServerByStableNameRequest> serverRegistrationRequest,
            Consumer<InferrisServer> fallbackRegistrationCallback
    ) {
        Objects.requireNonNull(restClient, "restClient");
        Objects.requireNonNull(cacheSettings, "cacheSettings");

        return new InferrisServices(
                new ActorService(restClient.actors(), cacheSettings),
                new CatalogService(restClient.groups(), restClient.ranks(), restClient.badges(), restClient.servers(), cacheSettings),
                new PermissionService(restClient.permissions(), cacheSettings),
                new PlayerService(restClient.players(), restClient.authorizedPlayers(), cacheSettings),
                new ServerService(
                        restClient.servers(),
                        restClient.serverInstances(),
                        restClient.authorizedServerInstances(),
                        cacheSettings,
                        serverRegistrationRequest,
                        fallbackRegistrationCallback
                ),
                new PunishmentService(restClient.punishments(), cacheSettings),
                new ChatMessageService(restClient.chatMessages()),
                new ReportService(restClient.reports())
        );
    }

    public ActorService actors() {
        return actors;
    }

    public CatalogService catalog() {
        return catalog;
    }

    public PermissionService permissions() {
        return permissions;
    }

    public PlayerService players() {
        return players;
    }

    public ServerService servers() {
        return servers;
    }

    public PunishmentService punishments() {
        return punishments;
    }

    public ChatMessageService chatMessages() {
        return chatMessages;
    }

    public ReportService reports() {
        return reports;
    }
}
