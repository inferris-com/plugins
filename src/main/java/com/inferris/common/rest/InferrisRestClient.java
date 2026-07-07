package com.inferris.common.rest;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.inferris.common.logging.InferrisLogger;
import com.inferris.common.rest.api.ActorApi;
import com.inferris.common.rest.api.CatalogApi;
import com.inferris.common.rest.api.ChatMessageApi;
import com.inferris.common.rest.api.HealthApi;
import com.inferris.common.rest.api.ModCaseApi;
import com.inferris.common.rest.api.PermissionApi;
import com.inferris.common.rest.api.PlayerApi;
import com.inferris.common.rest.api.PunishmentApi;
import com.inferris.common.rest.api.ReportApi;
import com.inferris.common.rest.api.ServerApi;
import com.inferris.common.rest.api.WatchlistApi;
import com.inferris.common.rest.http.ApiKeyInterceptor;
import com.inferris.common.rest.http.RestDiagnosticsInterceptor;
import com.inferris.common.rest.http.UserAgentInterceptor;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.util.Objects;

public final class InferrisRestClient {
    private final InferrisRestClientConfig config;
    private final OkHttpClient httpClient;
    private final Retrofit retrofit;
    private final HealthApi health;
    private final CatalogApi catalog;
    private final ActorApi actors;
    private final PlayerApi players;
    private final ServerApi servers;
    private final PermissionApi permissions;
    private final ChatMessageApi chatMessages;
    private final PunishmentApi punishments;
    private final ReportApi reports;
    private final ModCaseApi modCases;
    private final WatchlistApi watchlist;

    private InferrisRestClient(InferrisRestClientConfig config, OkHttpClient httpClient, Retrofit retrofit) {
        this.config = config;
        this.httpClient = httpClient;
        this.retrofit = retrofit;
        this.health = retrofit.create(HealthApi.class);
        this.catalog = retrofit.create(CatalogApi.class);
        this.actors = retrofit.create(ActorApi.class);
        this.players = retrofit.create(PlayerApi.class);
        this.servers = retrofit.create(ServerApi.class);
        this.permissions = retrofit.create(PermissionApi.class);
        this.chatMessages = retrofit.create(ChatMessageApi.class);
        this.punishments = retrofit.create(PunishmentApi.class);
        this.reports = retrofit.create(ReportApi.class);
        this.modCases = retrofit.create(ModCaseApi.class);
        this.watchlist = retrofit.create(WatchlistApi.class);
    }

    public static InferrisRestClient create(InferrisRestClientConfig config) {
        return create(config, InferrisLogger.NOOP);
    }

    public static InferrisRestClient create(InferrisRestClientConfig config, InferrisLogger logger) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(logger, "logger");

        OkHttpClient.Builder httpClientBuilder = new OkHttpClient.Builder()
                .connectTimeout(config.connectTimeout())
                .readTimeout(config.readTimeout())
                .writeTimeout(config.writeTimeout())
                .addInterceptor(new UserAgentInterceptor(config.userAgent()))
                .addInterceptor(new ApiKeyInterceptor(config.apiKey()));

        if (config.diagnosticsEnabled() || config.diagnosticsSlowThresholdMs() > 0) {
            httpClientBuilder.addInterceptor(new RestDiagnosticsInterceptor(
                    logger,
                    config.diagnosticsEnabled(),
                    config.diagnosticsSlowThresholdMs()
            ));
        }

        OkHttpClient httpClient = httpClientBuilder.build();

        Gson gson = new GsonBuilder().create();
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(config.baseUrl())
                .client(httpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build();

        return new InferrisRestClient(config, httpClient, retrofit);
    }

    public static InferrisRestClient fromEnvironment() {
        return create(InferrisRestClientConfig.fromEnvironment());
    }

    public InferrisRestClientConfig config() {
        return config;
    }

    public OkHttpClient httpClient() {
        return httpClient;
    }

    public Retrofit retrofit() {
        return retrofit;
    }

    public HealthApi health() {
        return health;
    }

    public CatalogApi catalog() {
        return catalog;
    }

    public ActorApi actors() {
        return actors;
    }

    public PlayerApi players() {
        return players;
    }

    public ServerApi servers() {
        return servers;
    }

    public PermissionApi permissions() {
        return permissions;
    }

    public ChatMessageApi chatMessages() {
        return chatMessages;
    }

    public PunishmentApi punishments() {
        return punishments;
    }

    public ReportApi reports() {
        return reports;
    }

    public ModCaseApi modCases() {
        return modCases;
    }

    public WatchlistApi watchlist() {
        return watchlist;
    }

}
