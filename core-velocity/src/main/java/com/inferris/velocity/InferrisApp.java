package com.inferris.velocity;

import com.google.inject.Guice;
import com.google.inject.Inject;
import com.google.inject.Injector;
import com.inferris.common.service.CacheBootstrapper;
import com.inferris.common.service.ServerService;
import com.inferris.velocity.command.ChannelCommand;
import com.inferris.velocity.command.VanishCommand;
import com.inferris.velocity.runtime.VelocityVanishRuntime;
import com.inferris.velocity.command.ModerationCommand;
import com.inferris.velocity.command.PermissionsCommand;
import com.inferris.velocity.command.PermissionTestCommand;
import com.inferris.velocity.command.PlayerToolsCommand;
import com.inferris.velocity.command.ProfileCommand;
import com.inferris.velocity.command.DirectMessageCommand;
import com.inferris.velocity.command.ReportCommand;
import com.inferris.velocity.command.ServerCommand;
import com.inferris.velocity.command.StaffChatCommand;
import com.inferris.velocity.command.StaffLookupCommand;
import com.inferris.velocity.config.InferrisVelocityConfig;
import com.inferris.velocity.di.InferrisVelocityModule;
import com.inferris.velocity.listener.PlayerJoinListener;
import com.inferris.velocity.listener.PunishmentEnforcementListener;
import com.inferris.velocity.listener.SessionForwardingListener;
import com.inferris.velocity.permission.VelocityPermissionBridge;
import com.inferris.velocity.runtime.VelocityPunishmentRuntime;
import com.inferris.velocity.runtime.VelocityPlayerSessions;
import com.inferris.velocity.runtime.VelocityReportRuntime;
import com.inferris.velocity.runtime.VelocityDirectMessageRuntime;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import org.slf4j.Logger;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Plugin(id = "inferris", name = "Inferris Velocity", version = "0.1.0-SNAPSHOT",
        url = "https://inferris.com", description = "I did it!", authors = {"Refrizor"})
public class InferrisApp {

    private final ProxyServer server;
    private final Logger logger;
    private final Injector injector;

    @Inject
    public InferrisApp(ProxyServer server, Logger logger, @DataDirectory Path dataDirectory) {
        this.server = server;
        this.logger = logger;
        this.injector = createInjector(dataDirectory);

        logger.info("Inferris Velocity constructed.");
    }

    private Injector createInjector(Path dataDirectory) {
        try {
            InferrisVelocityConfig config = InferrisVelocityConfig.load(dataDirectory);
            return Guice.createInjector(new InferrisVelocityModule(this, server, logger, config));
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load Inferris Velocity configuration.", exception);
        }
    }

    @Subscribe
    public void onProxyInitialize(ProxyInitializeEvent event) {
        logBootContext();
        registerListeners();
        registerCommands();
        injector.getInstance(VelocityVanishRuntime.class).start();
        injector.getInstance(VelocityPunishmentRuntime.class).start();
        injector.getInstance(VelocityReportRuntime.class).start();
        injector.getInstance(VelocityDirectMessageRuntime.class).start();
        injector.getInstance(VelocityPlayerSessions.class).startHeartbeat();
        registerServerIdentity();
        warmCaches();

        logger.info("Inferris Velocity initialized.");
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        injector.getInstance(VelocityVanishRuntime.class).close();
        injector.getInstance(VelocityPunishmentRuntime.class).close();
        injector.getInstance(VelocityDirectMessageRuntime.class).close();
        injector.getInstance(VelocityReportRuntime.class).close();
        injector.getInstance(VelocityPlayerSessions.class).close();
    }

    private void registerListeners() {
        server.getEventManager().register(this, injector.getInstance(VelocityVanishRuntime.class));
        server.getEventManager().register(this, injector.getInstance(PlayerJoinListener.class));
        server.getEventManager().register(this, injector.getInstance(PunishmentEnforcementListener.class));
        server.getEventManager().register(this, injector.getInstance(com.inferris.velocity.listener.ServerAccessListener.class));
        server.getEventManager().register(this, injector.getInstance(SessionForwardingListener.class));
        server.getEventManager().register(this, injector.getInstance(VelocityPermissionBridge.class));
    }

    private void registerCommands() {
        var directMessages = injector.getInstance(DirectMessageCommand.class);
        server.getCommandManager().register(server.getCommandManager().metaBuilder("msg").aliases("m", "tell", "w").plugin(this).build(), directMessages);
        server.getCommandManager().register(server.getCommandManager().metaBuilder("reply").aliases("r").plugin(this).build(), directMessages);
        for (String name : List.of("messages", "ignore", "unignore")) {
            server.getCommandManager().register(server.getCommandManager().metaBuilder(name).plugin(this).build(), directMessages);
        }
        server.getCommandManager().register(server.getCommandManager().metaBuilder("vanish").plugin(this).build(),
                injector.getInstance(VanishCommand.class));
        CommandMeta permissionMeta = server.getCommandManager()
                .metaBuilder("inferrisperm")
                .aliases("iperm")
                .plugin(this)
                .build();
        server.getCommandManager().register(permissionMeta, injector.getInstance(PermissionTestCommand.class));

        CommandMeta channelMeta = server.getCommandManager()
                .metaBuilder("channel")
                .plugin(this)
                .build();
        server.getCommandManager().register(channelMeta, injector.getInstance(ChannelCommand.class));

        CommandMeta staffChatMeta = server.getCommandManager()
                .metaBuilder("staffchat")
                .aliases("sc")
                .plugin(this)
                .build();
        server.getCommandManager().register(staffChatMeta, injector.getInstance(StaffChatCommand.class));

        ModerationCommand moderation = injector.getInstance(ModerationCommand.class);
        for (String name : List.of("ban", "mute", "warn", "kick", "unban", "unmute", "infractions", "infraction")) {
            server.getCommandManager().register(server.getCommandManager().metaBuilder(name).plugin(this).build(), moderation);
        }

        PlayerToolsCommand playerTools = injector.getInstance(PlayerToolsCommand.class);
        for (String name : List.of("rank", "badge", "inferris")) {
            server.getCommandManager().register(server.getCommandManager().metaBuilder(name).plugin(this).build(), playerTools);
        }
        server.getCommandManager().register(
                server.getCommandManager().metaBuilder("profile").plugin(this).build(),
                injector.getInstance(ProfileCommand.class)
        );
        server.getCommandManager().register(
                server.getCommandManager().metaBuilder("stafflookup").plugin(this).build(),
                injector.getInstance(StaffLookupCommand.class)
        );
        server.getCommandManager().register(
                server.getCommandManager().metaBuilder("permissions").aliases("perms").plugin(this).build(),
                injector.getInstance(PermissionsCommand.class)
        );
        ServerCommand serverCommand = injector.getInstance(ServerCommand.class);
        for (String name : List.of("network", "server")) {
            server.getCommandManager().register(server.getCommandManager().metaBuilder(name).plugin(this).build(), serverCommand);
        }

        server.getCommandManager().register(
                server.getCommandManager().metaBuilder("report").plugin(this).build(),
                injector.getInstance(ReportCommand.class)
        );
    }

    private void warmCaches() {
        InferrisVelocityConfig config = injector.getInstance(InferrisVelocityConfig.class);
        CacheBootstrapper bootstrapper = injector.getInstance(CacheBootstrapper.class);
        VelocityTaskExecutor executor = injector.getInstance(VelocityTaskExecutor.class);
        logger.info(
                "Inferris Velocity cache bootstrap starting. includeInactive={} permissionKeys={} serverTtlSeconds={}.",
                config.cacheIncludeInactive(),
                config.cachePermissionKeys(),
                config.cacheServerTtl().toSeconds()
        );
        bootstrapper.warmAsync()
                .thenAcceptAsync(
                        report -> logger.info(
                                "Inferris startup cache warmup finished with {} entries.",
                                report.totalEntries()
                        ),
                        executor
                )
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to warm Inferris startup caches.", exception);
                    return null;
                }, executor);
    }

    private void registerServerIdentity() {
        InferrisVelocityConfig config = injector.getInstance(InferrisVelocityConfig.class);
        ServerService servers = injector.getInstance(ServerService.class);
        VelocityTaskExecutor executor = injector.getInstance(VelocityTaskExecutor.class);

        logger.info("Registering Inferris Velocity server identity by exact name '{}'.", config.serverName());
        servers.registerServer(config.serverRegistrationRequest()).thenAcceptAsync(serverResponse -> {
            logger.info(
                    "Inferris Velocity server registration returned id {} for exact name '{}'.",
                    serverResponse.id(),
                    serverResponse.name()
            );
            persistServerId(config, serverResponse.id());
        }, executor)
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to register Inferris Velocity server identity.", exception);
                    return null;
                }, executor);
    }

    private void persistServerId(InferrisVelocityConfig config, UUID serverId) {
        if (serverId.equals(config.serverId())) {
            return;
        }

        try {
            config.persistServerId(serverId);
            logger.info("Updated cached Inferris server id for {} to {}.", config.serverName(), serverId);
        } catch (IOException exception) {
            logger.warn("Failed to persist Inferris server id {}.", serverId, exception);
        }
    }

    private void logBootContext() {
        InferrisVelocityConfig config = injector.getInstance(InferrisVelocityConfig.class);
        logger.info(
                "Inferris Velocity boot context: name='{}' type={} environment={} port={} version={} cachedServerId={} failOpenOnAccessError={} apiHost={} redisHost={}.",
                config.serverName(),
                config.serverType(),
                config.serverEnvironment(),
                config.serverPort(),
                config.serverVersion(),
                config.serverId(),
                config.failOpenOnAccessError(),
                hostOnly(config.apiBaseUrl()),
                hostOnly(config.redisUrl())
        );
    }

    private static String hostOnly(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }

        try {
            URI uri = new URI(value);
            if (uri.getHost() != null) {
                return uri.getHost();
            }
        } catch (URISyntaxException ignored) {
            // Fall through to a conservative non-secret display value.
        }

        int slash = value.indexOf('/');
        String withoutPath = slash >= 0 ? value.substring(0, slash) : value;
        int at = withoutPath.lastIndexOf('@');
        return at >= 0 ? withoutPath.substring(at + 1) : withoutPath;
    }
}
