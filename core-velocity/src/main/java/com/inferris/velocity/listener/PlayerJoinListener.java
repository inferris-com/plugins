package com.inferris.velocity.listener;

import com.google.inject.Inject;
import com.inferris.common.service.PlayerService;
import com.inferris.velocity.di.InferrisPlugin;
import com.inferris.velocity.runtime.VelocityPlayerSessions;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

import java.util.concurrent.TimeUnit;

public class PlayerJoinListener {
    private final Object plugin;
    private final ProxyServer proxy;
    private final Logger logger;
    private final PlayerService players;
    private final VelocityPlayerSessions sessions;
    private final VelocityTaskExecutor executor;

    @Inject
    public PlayerJoinListener(
            @InferrisPlugin Object plugin,
            ProxyServer proxy,
            Logger logger,
            PlayerService players,
            VelocityPlayerSessions sessions,
            VelocityTaskExecutor executor
    ) {
        this.plugin = plugin;
        this.proxy = proxy;
        this.logger = logger;
        this.players = players;
        this.sessions = sessions;
        this.executor = executor;
    }

    @Subscribe
    public void onPostLogin(PostLoginEvent event) {
        proxy.getScheduler().buildTask(plugin, () -> {
            var currentPlayer = proxy.getPlayer(event.getPlayer().getUniqueId());
            if (currentPlayer.isEmpty() || currentPlayer.get() != event.getPlayer()) {
                return;
            }

            logger.info("Loading Inferris player context for {}.", event.getPlayer().getUsername());

            sessions.start(event.getPlayer())
                    .thenCompose(_credential -> players.getPlayerByMojangId(event.getPlayer().getUniqueId()))
                    .thenAcceptAsync(context -> event.getPlayer().sendMessage(Component.text(
                            "Inferris: " + context.username()
                                    + " actor=" + context.actorId()
                                    + " ranks=" + context.rankAssignments().size()
                                    + " badges=" + context.badges().size()
                    )), executor)
                    .exceptionallyAsync(exception -> {
                        logger.warn(
                                "Failed to load Inferris player context for {}.",
                                event.getPlayer().getUsername(),
                                exception
                        );
                        return null;
                    }, executor);
        }).delay(1L, TimeUnit.SECONDS).schedule();
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        sessions.end(event.getPlayer().getUniqueId());
    }
}
