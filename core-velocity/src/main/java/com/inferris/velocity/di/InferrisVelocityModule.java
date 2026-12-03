package com.inferris.velocity.di;

import com.google.inject.AbstractModule;
import com.inferris.common.event.InferrisEventClients;
import com.inferris.common.event.PunishmentEventService;
import com.inferris.common.event.ReportEventService;
import com.inferris.common.logging.InferrisLogger;
import com.inferris.common.redis.RedisEventBus;
import com.inferris.common.rest.InferrisRestClient;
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
import com.inferris.common.service.VanishService;
import com.inferris.common.service.PunishmentService;
import com.inferris.common.service.ReportService;
import com.inferris.common.service.ServerAccessEvaluator;
import com.inferris.common.service.ServerService;
import com.inferris.common.service.DirectMessageService;
import com.inferris.common.service.ServerMetricsService;
import com.inferris.common.service.StaffAuthorizationService;
import com.inferris.velocity.config.InferrisVelocityConfig;
import com.inferris.velocity.logging.VelocityInferrisLogger;
import com.inferris.velocity.runtime.VelocityPlayerSessions;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.proxy.ProxyServer;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.UUID;

public class InferrisVelocityModule extends AbstractModule {
    private final Object plugin;
    private final ProxyServer proxy;
    private final Logger logger;
    private final InferrisVelocityConfig config;

    public InferrisVelocityModule(Object plugin, ProxyServer proxy, Logger logger, InferrisVelocityConfig config) {
        this.plugin = plugin;
        this.proxy = proxy;
        this.logger = logger;
        this.config = config;
    }

    @Override
    protected void configure() {
        InferrisLogger inferrisLogger = new VelocityInferrisLogger(logger);
        InferrisRestClient restClient = InferrisRestClient.create(config.restClientConfig(), inferrisLogger);
        InferrisServices services = InferrisServices.create(
                restClient,
                config.cacheSettings(),
                config::serverRegistrationRequest,
                server -> persistFallbackServerId(server.id())
        );
        RedisEventBus redisEventBus = new RedisEventBus(config.redisPubSubConfig());
        InferrisEventClients eventClients = InferrisEventClients.create(redisEventBus);
        VelocityTaskExecutor velocityTaskExecutor = new VelocityTaskExecutor(plugin, proxy);
        StaffAuthorizationService staffAuthorization = new StaffAuthorizationService(services.catalog(), services.players());
        ServerAccessEvaluator serverAccessEvaluator = new ServerAccessEvaluator(services.catalog(), services.permissions());
        InferrisPermissionService inferrisPermissions = new InferrisPermissionService(
                services.players(),
                services.permissions(),
                services.catalog(),
                config.cacheSettings()
        );

        bind(Object.class).annotatedWith(InferrisPlugin.class).toInstance(plugin);
        bind(ProxyServer.class).toInstance(proxy);
        bind(Logger.class).toInstance(logger);
        bind(InferrisLogger.class).toInstance(inferrisLogger);
        bind(VelocityTaskExecutor.class).toInstance(velocityTaskExecutor);
        bind(InferrisVelocityConfig.class).toInstance(config);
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

        bind(ActorService.class).toInstance(services.actors());
        bind(CatalogService.class).toInstance(services.catalog());
        bind(PermissionService.class).toInstance(services.permissions());
        bind(PlayerService.class).toInstance(services.players());
        bind(VanishService.class).toInstance(new VanishService(services.players(), staffAuthorization));
        bind(ServerService.class).toInstance(services.servers());
        bind(DirectMessageService.class).toInstance(new DirectMessageService(restClient.authorizedDirectMessages()));
        bind(ServerMetricsService.class).toInstance(new ServerMetricsService(restClient));
        bind(PunishmentService.class).toInstance(services.punishments());
        bind(ChatMessageService.class).toInstance(services.chatMessages());
        bind(ReportService.class).toInstance(services.reports());
        bind(VelocityPlayerSessions.class).asEagerSingleton();
    }

    private void persistFallbackServerId(UUID serverId) {
        if (serverId.equals(config.serverId())) {
            return;
        }

        try {
            config.persistServerId(serverId);
            logger.info("Updated cached Inferris server id for {} to {} after fallback registration.", config.serverName(), serverId);
        } catch (IOException exception) {
            logger.warn("Failed to persist fallback Inferris server id {}.", serverId, exception);
        }
    }
}
