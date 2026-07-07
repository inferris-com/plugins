package com.inferris.common.service;

import com.inferris.common.rest.InferrisRestClient;
import com.inferris.common.rest.client.ActorClient;
import com.inferris.common.rest.client.CatalogClient;
import com.inferris.common.rest.client.ChatMessageClient;
import com.inferris.common.rest.client.PermissionClient;
import com.inferris.common.rest.client.PlayerClient;
import com.inferris.common.rest.client.PunishmentClient;
import com.inferris.common.rest.client.ReportClient;
import com.inferris.common.rest.client.ServerClient;
import com.inferris.common.rest.client.WatchlistClient;

import java.util.Objects;

public class InferrisServices {
    private final ActorService actors;
    private final CatalogService catalog;
    private final PermissionService permissions;
    private final PlayerService players;
    private final ServerService servers;
    private final PunishmentService punishments;
    private final ChatMessageService chatMessages;
    private final ReportService reports;
    private final WatchlistService watchlist;

    public InferrisServices(
            ActorService actors,
            CatalogService catalog,
            PermissionService permissions,
            PlayerService players,
            ServerService servers,
            PunishmentService punishments,
            ChatMessageService chatMessages,
            ReportService reports,
            WatchlistService watchlist
    ) {
        this.actors = Objects.requireNonNull(actors, "actors");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.players = Objects.requireNonNull(players, "players");
        this.servers = Objects.requireNonNull(servers, "servers");
        this.punishments = Objects.requireNonNull(punishments, "punishments");
        this.chatMessages = Objects.requireNonNull(chatMessages, "chatMessages");
        this.reports = Objects.requireNonNull(reports, "reports");
        this.watchlist = Objects.requireNonNull(watchlist, "watchlist");
    }

    public static InferrisServices create(InferrisRestClient restClient) {
        return create(restClient, CacheSettings.defaults());
    }

    public static InferrisServices create(InferrisRestClient restClient, CacheSettings cacheSettings) {
        Objects.requireNonNull(restClient, "restClient");
        Objects.requireNonNull(cacheSettings, "cacheSettings");

        return new InferrisServices(
                new ActorService(new ActorClient(restClient.actors()), cacheSettings),
                new CatalogService(new CatalogClient(restClient.catalog()), cacheSettings),
                new PermissionService(new PermissionClient(restClient.permissions()), cacheSettings),
                new PlayerService(new PlayerClient(restClient.players()), cacheSettings),
                new ServerService(new ServerClient(restClient.servers()), cacheSettings),
                new PunishmentService(new PunishmentClient(restClient.punishments()), cacheSettings),
                new ChatMessageService(new ChatMessageClient(restClient.chatMessages())),
                new ReportService(new ReportClient(restClient.reports())),
                new WatchlistService(new WatchlistClient(restClient.watchlist()))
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

    public WatchlistService watchlist() {
        return watchlist;
    }
}
