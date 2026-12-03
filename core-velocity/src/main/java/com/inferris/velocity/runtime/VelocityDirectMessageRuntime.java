package com.inferris.velocity.runtime;

import com.google.gson.Gson;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.inferris.common.domain.chat.DirectMessageEvent;
import com.inferris.common.redis.RedisEventBus;
import com.inferris.common.redis.RedisSubscription;
import com.inferris.common.rest.InferrisApiException;
import com.inferris.common.service.DirectMessageService;
import com.inferris.common.service.ServerService;
import com.inferris.velocity.command.DirectMessageRenderer;
import com.inferris.velocity.config.InferrisVelocityConfig;
import com.velocitypowered.api.proxy.ProxyServer;
import org.slf4j.Logger;
import java.util.concurrent.CompletableFuture;

@Singleton
public final class VelocityDirectMessageRuntime implements AutoCloseable {
    private final RedisEventBus events;
    private final DirectMessageService messages;
    private final VelocityPlayerSessions sessions;
    private final ServerService servers;
    private final InferrisVelocityConfig config;
    private final ProxyServer proxy;
    private final VelocityTaskExecutor executor;
    private final Logger logger;
    private final Gson gson = new Gson();
    private volatile RedisSubscription subscription;
    private volatile boolean closed;

    @Inject
    public VelocityDirectMessageRuntime(RedisEventBus events, DirectMessageService messages, VelocityPlayerSessions sessions,
            ServerService servers, InferrisVelocityConfig config, ProxyServer proxy, VelocityTaskExecutor executor, Logger logger) {
        this.events = events;
        this.messages = messages;
        this.sessions = sessions;
        this.servers = servers;
        this.config = config;
        this.proxy = proxy;
        this.executor = executor;
        this.logger = logger;
    }

    public void start() {
        if (subscription != null) return;
        closed = false;
        subscription = events.subscribeRaw(DirectMessageEvent.CHANNEL, payload -> {
            try {
                var event = gson.fromJson(payload, DirectMessageEvent.class);
                if (event != null && event.valid()) receive(event);
            } catch (RuntimeException error) {
                logger.debug("Ignored malformed direct message routing notification.");
            }
        });
        logger.info("Subscribed to Inferris direct message events.");
    }

    private void receive(DirectMessageEvent event) {
        if (closed) return;
        var player = proxy.getPlayer(event.recipientMojangId()).orElse(null);
        if (player == null || !player.isActive()) return;
        // Never start a new session on a delivery event. Only the already-connected session may claim it.
        var credential = sessions.credential(player.getUniqueId()).orElse(null);
        if (credential == null) return;
        servers.getServerByName(config.serverName()).thenCompose(server -> {
            if (closed || !server.id().equals(event.proxyServerId()) || !player.isActive()) return CompletableFuture.completedFuture(null);
            return messages.claim(credential, event.messageId()).thenComposeAsync(message -> {
                if (closed || !event.messageId().equals(message.messageId()) || !player.isActive()
                        || proxy.getPlayer(player.getUniqueId()).orElse(null) != player
                        || !sessions.credential(player.getUniqueId()).filter(credential::equals).isPresent()) {
                    return CompletableFuture.completedFuture(null);
                }
                player.sendMessage(DirectMessageRenderer.message(true, message.senderPlayerId(), message.senderUsername(), message.message()));
                return messages.acknowledge(credential, event.messageId());
            }, executor);
        }).exceptionally(error -> {
            Throwable cause = error;
            while (cause.getCause() != null && cause.getCause() != cause) cause = cause.getCause();
            if (!(cause instanceof InferrisApiException api && api.statusCode() == 404)) {
                // Do not log API bodies or private message text.
                logger.debug("Direct message {} delivery was not acknowledged.", event.messageId());
            }
            return null;
        });
    }

    @Override
    public void close() {
        closed = true;
        if (subscription != null) {
            subscription.close();
            subscription = null;
        }
    }
}
