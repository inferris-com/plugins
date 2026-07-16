package com.inferris.velocity.listener;

import com.google.inject.Inject;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.server.ServerLockdown;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.ServerAccessEvaluator;
import com.inferris.common.service.ServerService;
import com.inferris.velocity.config.InferrisVelocityConfig;
import com.inferris.velocity.runtime.VelocityPlayerSessions;
import com.velocitypowered.api.event.EventTask;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class ServerAccessListener {
    private final Logger logger;
    private final InferrisVelocityConfig config;
    private final PlayerService players;
    private final ServerService servers;
    private final ServerAccessEvaluator evaluator;
    private final VelocityPlayerSessions sessions;

    @Inject
    public ServerAccessListener(
            Logger logger,
            InferrisVelocityConfig config,
            PlayerService players,
            ServerService servers,
            ServerAccessEvaluator evaluator,
            VelocityPlayerSessions sessions
    ) {
        this.logger = logger;
        this.config = config;
        this.players = players;
        this.servers = servers;
        this.evaluator = evaluator;
        this.sessions = sessions;
    }

    @Subscribe
    public EventTask onServerPreConnect(ServerPreConnectEvent event) {
        Player velocityPlayer = event.getPlayer();
        String targetName = event.getOriginalServer().getServerInfo().getName();

        CompletableFuture<Void> check = sessions.start(velocityPlayer)
                .thenCompose(_credential -> players.getPlayerByMojangId(velocityPlayer.getUniqueId()))
                .thenCompose(player -> evaluateTargetAccess(player, targetName))
                .thenAccept(decision -> {
                    if (!decision.allowed()) {
                        deny(event, velocityPlayer, decision.reason());
                    }
                })
                .exceptionally(exception -> {
                    logger.warn(
                            "Failed to evaluate server access for {} -> {}.",
                            velocityPlayer.getUsername(),
                            targetName,
                            exception
                    );
                    if (!config.failOpenOnAccessError()) {
                        deny(event, velocityPlayer, "Server access could not be verified. Try again shortly.");
                    }
                    return null;
                });

        return EventTask.resumeWhenComplete(check);
    }

    private CompletableFuture<ServerAccessEvaluator.AccessDecision> evaluateTargetAccess(
            InferrisPlayer player,
            String targetName
    ) {
        return servers.getServerByName(targetName).thenCompose(target -> {
            var access = servers.getAccess(target.id());
            CompletableFuture<Optional<ServerLockdown>> localLockdown = servers.getActiveLockdown(target.id());
            CompletableFuture<Optional<ServerLockdown>> globalLockdown = servers.getActiveGlobalLockdown();

            return access.thenCompose(policy -> evaluator.evaluateAccess(player, policy))
                    .thenCompose(decision -> decision.allowed()
                            ? evaluateLockdown(player, localLockdown)
                            : CompletableFuture.completedFuture(decision))
                    .thenCompose(decision -> decision.allowed()
                            ? evaluateLockdown(player, globalLockdown)
                            : CompletableFuture.completedFuture(decision));
        });
    }

    private CompletableFuture<ServerAccessEvaluator.AccessDecision> evaluateLockdown(
            InferrisPlayer player,
            CompletableFuture<Optional<ServerLockdown>> lockdown
    ) {
        return lockdown.thenCompose(active -> active
                .map(value -> evaluator.evaluateLockdown(player, value))
                .orElseGet(() -> CompletableFuture.completedFuture(ServerAccessEvaluator.AccessDecision.allow())));
    }

    private void deny(ServerPreConnectEvent event, Player player, String reason) {
        player.sendMessage(Component.text(reason));
        event.setResult(ServerPreConnectEvent.ServerResult.denied());
    }
}
