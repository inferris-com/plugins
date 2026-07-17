package com.inferris.velocity.listener;

import com.google.inject.Inject;
import com.inferris.common.session.SessionForwardingMessage;
import com.inferris.velocity.di.InferrisPlugin;
import com.inferris.velocity.runtime.VelocityPlayerSessions;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.messages.ChannelIdentifier;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import org.slf4j.Logger;

import java.util.concurrent.TimeUnit;

public class SessionForwardingListener {
    public static final ChannelIdentifier CHANNEL = MinecraftChannelIdentifier.from(SessionForwardingMessage.CHANNEL);

    private static final int MAX_ATTEMPTS = 5;
    private static final long RETRY_DELAY_MILLIS = 250L;

    private final Object plugin;
    private final ProxyServer proxy;
    private final Logger logger;
    private final VelocityPlayerSessions sessions;

    @Inject
    public SessionForwardingListener(
            @InferrisPlugin Object plugin,
            ProxyServer proxy,
            Logger logger,
            VelocityPlayerSessions sessions
    ) {
        this.plugin = plugin;
        this.proxy = proxy;
        this.logger = logger;
        this.sessions = sessions;
    }

    @Subscribe
    public void onServerPostConnect(ServerPostConnectEvent event) {
        sessions.credentialOrStart(event.getPlayer())
                .thenAccept(credential -> forwardWhenConnected(event, credential, 1))
                .exceptionally(exception -> {
                    logger.warn(
                            "Failed to prepare Inferris network session forwarding for {}.",
                            event.getPlayer().getUsername(),
                            exception
                    );
                    return null;
                });
    }

    private void forwardWhenConnected(ServerPostConnectEvent event, com.inferris.common.rest.domain.ActorCredential credential, int attempt) {
        event.getPlayer().getCurrentServer().ifPresentOrElse(
                connection -> forward(event, connection, credential, attempt),
                () -> retryOrWarn(event, credential, attempt)
        );
    }

    private void forward(
            ServerPostConnectEvent event,
            ServerConnection connection,
            com.inferris.common.rest.domain.ActorCredential credential,
            int attempt
    ) {
        boolean delivered = connection.sendPluginMessage(
                CHANNEL,
                SessionForwardingMessage.encode(event.getPlayer().getUniqueId(), credential)
        );
        if (delivered) {
            logger.debug(
                    "Forwarded Inferris network session for {} to backend {}.",
                    event.getPlayer().getUsername(),
                    connection.getServerInfo().getName()
            );
            return;
        }

        retryOrWarn(event, credential, attempt);
    }

    private void retryOrWarn(
            ServerPostConnectEvent event,
            com.inferris.common.rest.domain.ActorCredential credential,
            int attempt
    ) {
        if (attempt >= MAX_ATTEMPTS) {
            logger.warn(
                    "Failed to forward Inferris network session for {} after {} attempts; backend visit will not start.",
                    event.getPlayer().getUsername(),
                    attempt
            );
            return;
        }

        proxy.getScheduler()
                .buildTask(plugin, () -> forwardWhenConnected(event, credential, attempt + 1))
                .delay(RETRY_DELAY_MILLIS, TimeUnit.MILLISECONDS)
                .schedule();
    }
}
