package com.inferris.common.rest;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.inferris.common.logging.InferrisLogger;
import com.inferris.common.rest.generated.api.ActorsApi;
import com.inferris.common.rest.generated.api.BadgesApi;
import com.inferris.common.rest.generated.api.ChatMessagesApi;
import com.inferris.common.rest.generated.api.GroupsApi;
import com.inferris.common.rest.generated.api.ModCasesApi;
import com.inferris.common.rest.generated.api.MetricsApi;
import com.inferris.common.rest.generated.api.PermissionsApi;
import com.inferris.common.rest.generated.api.PlayersApi;
import com.inferris.common.rest.generated.api.PunishmentsApi;
import com.inferris.common.rest.generated.api.RanksApi;
import com.inferris.common.rest.generated.api.ReportsApi;
import com.inferris.common.rest.generated.api.ServerInstancesApi;
import com.inferris.common.rest.generated.api.ServersApi;
import com.inferris.common.rest.generated.api.SystemApi;
import com.inferris.common.rest.api.AuthorizedServerInstancesApi;
import com.inferris.common.rest.api.AuthorizedPlayersApi;
import com.inferris.common.rest.api.AuthorizedDirectMessagesApi;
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
    private final SystemApi health;
    private final GroupsApi groups;
    private final RanksApi ranks;
    private final BadgesApi badges;
    private final ActorsApi actors;
    private final PlayersApi players;
    private final AuthorizedPlayersApi authorizedPlayers;
    private final AuthorizedDirectMessagesApi authorizedDirectMessages;
    private final ServerInstancesApi serverInstances;
    private final AuthorizedServerInstancesApi authorizedServerInstances;
    private final ServersApi servers;
    private final PermissionsApi permissions;
    private final ChatMessagesApi chatMessages;
    private final PunishmentsApi punishments;
    private final ReportsApi reports;
    private final ModCasesApi modCases;
    private final MetricsApi metrics;

    private InferrisRestClient(InferrisRestClientConfig config, OkHttpClient httpClient, Retrofit retrofit) {
        this.config = config;
        this.httpClient = httpClient;
        this.retrofit = retrofit;
        this.health = retrofit.create(SystemApi.class);
        this.groups = retrofit.create(GroupsApi.class);
        this.ranks = retrofit.create(RanksApi.class);
        this.badges = retrofit.create(BadgesApi.class);
        this.actors = retrofit.create(ActorsApi.class);
        this.players = retrofit.create(PlayersApi.class);
        this.authorizedPlayers = retrofit.create(AuthorizedPlayersApi.class);
        this.authorizedDirectMessages = retrofit.create(AuthorizedDirectMessagesApi.class);
        this.serverInstances = retrofit.create(ServerInstancesApi.class);
        this.authorizedServerInstances = retrofit.create(AuthorizedServerInstancesApi.class);
        this.servers = retrofit.create(ServersApi.class);
        this.permissions = retrofit.create(PermissionsApi.class);
        this.chatMessages = retrofit.create(ChatMessagesApi.class);
        this.punishments = retrofit.create(PunishmentsApi.class);
        this.reports = retrofit.create(ReportsApi.class);
        this.modCases = retrofit.create(ModCasesApi.class);
        this.metrics = retrofit.create(MetricsApi.class);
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



    public AuthorizedDirectMessagesApi authorizedDirectMessages() { return authorizedDirectMessages; }

    public AuthorizedPlayersApi authorizedPlayers() {
        return authorizedPlayers;
    }

    public Retrofit retrofit() {
        return retrofit;
    }

    public MetricsApi metrics() {
        return metrics;
    }

    public SystemApi health() {
        return health;
    }

    public GroupsApi groups() {
        return groups;
    }

    public RanksApi ranks() {
        return ranks;
    }

    public BadgesApi badges() {
        return badges;
    }

    public ActorsApi actors() {
        return actors;
    }

    public PlayersApi players() {
        return players;
    }

    public ServerInstancesApi serverInstances() {
        return serverInstances;
    }

    public AuthorizedServerInstancesApi authorizedServerInstances() {
        return authorizedServerInstances;
    }

    public ServersApi servers() {
        return servers;
    }

    public PermissionsApi permissions() {
        return permissions;
    }

    public ChatMessagesApi chatMessages() {
        return chatMessages;
    }

    public PunishmentsApi punishments() {
        return punishments;
    }

    public ReportsApi reports() {
        return reports;
    }

    public ModCasesApi modCases() {
        return modCases;
    }

}
