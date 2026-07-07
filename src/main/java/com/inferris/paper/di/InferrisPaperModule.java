package com.inferris.paper.di;

import com.google.inject.AbstractModule;
import com.inferris.common.event.InferrisEventClients;
import com.inferris.common.event.PunishmentEventService;
import com.inferris.common.event.ReportEventService;
import com.inferris.common.logging.InferrisLogger;
import com.inferris.common.redis.RedisEventBus;
import com.inferris.common.rest.InferrisRestClient;
import com.inferris.common.rest.client.ActorClient;
import com.inferris.common.rest.client.PermissionClient;
import com.inferris.common.rest.client.PlayerClient;
import com.inferris.common.service.ActorService;
import com.inferris.common.service.CacheBootstrapConfig;
import com.inferris.common.service.CacheBootstrapper;
import com.inferris.common.service.CacheSettings;
import com.inferris.common.service.CatalogService;
import com.inferris.common.service.ChatMessageService;
import com.inferris.common.service.InferrisServices;
import com.inferris.common.service.InferrisPermissionService;
import com.inferris.common.service.PermissionService;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.PunishmentService;
import com.inferris.common.service.ReportService;
import com.inferris.common.service.ServerAccessEvaluator;
import com.inferris.common.service.ServerService;
import com.inferris.common.service.StaffAuthorizationService;
import com.inferris.common.service.WatchlistService;
import com.inferris.paper.InferrisPaperPlugin;
import com.inferris.paper.config.InferrisPaperConfig;
import com.inferris.paper.logging.PaperInferrisLogger;
import com.inferris.paper.runtime.PaperTaskExecutor;
import org.bukkit.Server;
import org.slf4j.Logger;

public class InferrisPaperModule extends AbstractModule {
    private final InferrisPaperPlugin plugin;
    private final Logger logger;
    private final InferrisPaperConfig config;

    public InferrisPaperModule(InferrisPaperPlugin plugin, Logger logger, InferrisPaperConfig config) {
        this.plugin = plugin;
        this.logger = logger;
        this.config = config;
    }

    @Override
    protected void configure() {
        InferrisLogger inferrisLogger = new PaperInferrisLogger(logger);
        InferrisRestClient restClient = InferrisRestClient.create(config.restClientConfig(), inferrisLogger);
        InferrisServices services = InferrisServices.create(restClient, config.cacheSettings());
        RedisEventBus redisEventBus = new RedisEventBus(config.redisPubSubConfig());
        InferrisEventClients eventClients = InferrisEventClients.create(redisEventBus);
        PaperTaskExecutor paperTaskExecutor = new PaperTaskExecutor(plugin);
        StaffAuthorizationService staffAuthorization = new StaffAuthorizationService(services.catalog(), services.players());
        ServerAccessEvaluator serverAccessEvaluator = new ServerAccessEvaluator(services.catalog(), services.permissions());
        InferrisPermissionService inferrisPermissions = new InferrisPermissionService(
                services.players(),
                services.permissions(),
                services.catalog(),
                config.cacheSettings()
        );

        bind(InferrisPaperPlugin.class).toInstance(plugin);
        bind(Server.class).toInstance(plugin.getServer());
        bind(Logger.class).toInstance(logger);
        bind(InferrisLogger.class).toInstance(inferrisLogger);
        bind(PaperTaskExecutor.class).toInstance(paperTaskExecutor);
        bind(InferrisPaperConfig.class).toInstance(config);
        bind(InferrisRestClient.class).toInstance(restClient);
        bind(InferrisServices.class).toInstance(services);
        bind(RedisEventBus.class).toInstance(redisEventBus);
        bind(InferrisEventClients.class).toInstance(eventClients);
        bind(PunishmentEventService.class).toInstance(new PunishmentEventService(eventClients.punishments(), services.punishments()));
        bind(ReportEventService.class).toInstance(new ReportEventService(eventClients.reports()));
        bind(StaffAuthorizationService.class).toInstance(staffAuthorization);
        bind(ServerAccessEvaluator.class).toInstance(serverAccessEvaluator);
        bind(InferrisPermissionService.class).toInstance(inferrisPermissions);
        bind(CacheSettings.class).toInstance(config.cacheSettings());
        bind(CacheBootstrapConfig.class).toInstance(config.cacheBootstrapConfig());
        bind(CacheBootstrapper.class).toInstance(new CacheBootstrapper(services, config.cacheBootstrapConfig(), inferrisLogger));

        bind(ActorClient.class).toInstance(new ActorClient(restClient.actors()));
        bind(PlayerClient.class).toInstance(new PlayerClient(restClient.players()));
        bind(PermissionClient.class).toInstance(new PermissionClient(restClient.permissions()));
        bind(ActorService.class).toInstance(services.actors());
        bind(CatalogService.class).toInstance(services.catalog());
        bind(PermissionService.class).toInstance(services.permissions());
        bind(PlayerService.class).toInstance(services.players());
        bind(ServerService.class).toInstance(services.servers());
        bind(PunishmentService.class).toInstance(services.punishments());
        bind(ChatMessageService.class).toInstance(services.chatMessages());
        bind(ReportService.class).toInstance(services.reports());
        bind(WatchlistService.class).toInstance(services.watchlist());
    }
}
