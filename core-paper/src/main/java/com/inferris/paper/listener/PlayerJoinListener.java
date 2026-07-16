package com.inferris.paper.listener;

import com.google.inject.Inject;
import com.inferris.common.domain.actor.Actor;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.service.ActorService;
import com.inferris.common.service.PlayerService;
import com.inferris.paper.runtime.PaperPlayerSessions;
import com.inferris.paper.runtime.PaperTaskExecutor;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.slf4j.Logger;

import java.util.concurrent.CompletableFuture;

public class PlayerJoinListener implements Listener {
    private final Logger logger;
    private final PlayerService players;
    private final ActorService actors;
    private final PaperPlayerSessions sessions;
    private final PaperTaskExecutor executor;

    @Inject
    public PlayerJoinListener(
            Logger logger,
            PlayerService players,
            ActorService actors,
            PaperPlayerSessions sessions,
            PaperTaskExecutor executor
    ) {
        this.logger = logger;
        this.players = players;
        this.actors = actors;
        this.sessions = sessions;
        this.executor = executor;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        logger.info("Loading Inferris player context for {}.", event.getPlayer().getName());

        CompletableFuture<InferrisPlayer> playerFuture = sessions.start(event.getPlayer())
                .thenCompose(_credential -> players.getPlayer(event.getPlayer().getUniqueId()));
        CompletableFuture<Actor> actorFuture = actors.getActorByPlayer(event.getPlayer().getUniqueId());

        playerFuture.thenCombine(actorFuture, PlayerContext::new)
                .thenAcceptAsync(context -> event.getPlayer().sendMessage(Component.text(
                        "Inferris: " + context.player().username()
                                + " actor=" + context.actor().id()
                                + " ranks=" + context.player().rankAssignments().size()
                                + " badges=" + context.player().badges().size()
                )), executor)
                .exceptionallyAsync(exception -> {
                    logger.warn(
                            "Failed to load Inferris player context for {}.",
                            event.getPlayer().getName(),
                            exception
                    );
                    return null;
                }, executor);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        sessions.end(event.getPlayer().getUniqueId());
    }

    private record PlayerContext(InferrisPlayer player, Actor actor) {
    }
}
