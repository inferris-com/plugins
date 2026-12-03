package com.inferris.paper;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.inferris.common.service.CacheBootstrapper;
import com.inferris.common.service.ServerService;
import com.inferris.paper.command.ChannelCommand;
import com.inferris.paper.command.VanishCommand;
import com.inferris.paper.runtime.PaperVanishRuntime;
import com.inferris.paper.runtime.PaperTabListRuntime;
import com.inferris.paper.command.PermissionTestCommand;
import com.inferris.paper.command.StaffChatCommand;
import com.inferris.paper.config.InferrisPaperConfig;
import com.inferris.paper.di.InferrisPaperModule;
import com.inferris.paper.listener.PlayerChatListener;
import com.inferris.paper.listener.PlayerJoinListener;
import com.inferris.paper.permission.PaperPermissionBridge;
import com.inferris.paper.runtime.PaperPlayerSessions;
import com.inferris.paper.runtime.PaperPunishmentRuntime;
import com.inferris.paper.runtime.PaperTaskExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.UUID;

public class InferrisPaperPlugin extends JavaPlugin {
    private Injector injector;

    @Override
    public void onEnable() {
        injector = createInjector();

        logBootContext();
        registerListeners();
        registerCommands();
        injector.getInstance(PaperVanishRuntime.class).start();
        injector.getInstance(PaperTabListRuntime.class).start();
        injector.getInstance(PaperPunishmentRuntime.class).start();
        injector.getInstance(PaperPlayerSessions.class).startHeartbeat();
        registerServerIdentity();
        warmCaches();

        getSLF4JLogger().info("Inferris Paper enabled.");
    }

    @Override
    public void onDisable() {
        if (injector != null) {
            injector.getInstance(PaperTabListRuntime.class).close();
            injector.getInstance(PaperVanishRuntime.class).close();
            injector.getInstance(PaperPunishmentRuntime.class).close();
            injector.getInstance(PaperPlayerSessions.class).close();
            injector.getInstance(PaperPermissionBridge.class).close();
        }
    }

    private Injector createInjector() {
        try {
            InferrisPaperConfig config = InferrisPaperConfig.load(getDataFolder().toPath());
            return Guice.createInjector(new InferrisPaperModule(this, getSLF4JLogger(), config));
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load Inferris Paper configuration.", exception);
        }
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(injector.getInstance(PaperVanishRuntime.class), this);
        getServer().getPluginManager().registerEvents(injector.getInstance(PaperTabListRuntime.class), this);
        getServer().getPluginManager().registerEvents(injector.getInstance(PlayerJoinListener.class), this);
        getServer().getPluginManager().registerEvents(injector.getInstance(PlayerChatListener.class), this);
        getServer().getPluginManager().registerEvents(injector.getInstance(PaperPermissionBridge.class), this);
    }

    private void registerCommands() {
        registerCommand("vanish", injector.getInstance(VanishCommand.class));
        registerCommand("inferrisperm", injector.getInstance(PermissionTestCommand.class));
        registerCommand("channel", injector.getInstance(ChannelCommand.class));
        registerCommand("staffchat", injector.getInstance(StaffChatCommand.class));
    }

    private void registerCommand(String name, org.bukkit.command.CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getSLF4JLogger().warn("Command {} is missing from plugin.yml.", name);
            return;
        }
        command.setExecutor(executor);
    }

    private void warmCaches() {
        InferrisPaperConfig config = injector.getInstance(InferrisPaperConfig.class);
        CacheBootstrapper bootstrapper = injector.getInstance(CacheBootstrapper.class);
        PaperTaskExecutor executor = injector.getInstance(PaperTaskExecutor.class);
        getSLF4JLogger().info(
                "Inferris Paper cache bootstrap starting. includeInactive={} permissionKeys={} serverTtlSeconds={}.",
                config.cacheIncludeInactive(),
                config.cachePermissionKeys(),
                config.cacheServerTtl().toSeconds()
        );
        bootstrapper.warmAsync()
                .thenAcceptAsync(
                        report -> getSLF4JLogger().info(
                                "Inferris startup cache warmup finished with {} entries.",
                                report.totalEntries()
                        ),
                        executor
                )
                .exceptionallyAsync(exception -> {
                    getSLF4JLogger().warn("Failed to warm Inferris startup caches.", exception);
                    return null;
                }, executor);
    }

    private void registerServerIdentity() {
        InferrisPaperConfig config = injector.getInstance(InferrisPaperConfig.class);
        ServerService servers = injector.getInstance(ServerService.class);
        PaperTaskExecutor executor = injector.getInstance(PaperTaskExecutor.class);

        getSLF4JLogger().info("Registering Inferris Paper server identity by exact name '{}'.", config.serverName());
        servers.registerServer(config.serverRegistrationRequest()).thenAcceptAsync(serverResponse -> {
            getSLF4JLogger().info(
                    "Inferris Paper server registration returned id {} for exact name '{}'.",
                    serverResponse.id(),
                    serverResponse.name()
            );
            persistServerId(config, serverResponse.id());
        }, executor)
                .exceptionallyAsync(exception -> {
                    getSLF4JLogger().warn("Failed to register Inferris Paper server identity.", exception);
                    return null;
                }, executor);
    }

    private void persistServerId(InferrisPaperConfig config, UUID serverId) {
        if (serverId.equals(config.serverId())) {
            return;
        }

        try {
            config.persistServerId(serverId);
            getSLF4JLogger().info("Updated cached Inferris server id for {} to {}.", config.serverName(), serverId);
        } catch (IOException exception) {
            getSLF4JLogger().warn("Failed to persist Inferris server id {}.", serverId, exception);
        }
    }

    private void logBootContext() {
        InferrisPaperConfig config = injector.getInstance(InferrisPaperConfig.class);
        getSLF4JLogger().info(
                "Inferris Paper boot context: name='{}' type={} environment={} port={} version={} cachedServerId={} failOpenOnAccessError={} apiHost={} redisHost={}.",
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
