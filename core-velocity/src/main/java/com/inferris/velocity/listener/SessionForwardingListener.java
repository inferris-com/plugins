package com.inferris.velocity.listener;

import com.google.inject.Inject;
import com.inferris.common.session.SessionForwardingMessage;
import com.inferris.velocity.runtime.VelocityPlayerSessions;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.ServerConnectedEvent;
import com.velocitypowered.api.proxy.messages.ChannelIdentifier;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import org.slf4j.Logger;

public class SessionForwardingListener {
    public static final ChannelIdentifier CHANNEL = MinecraftChannelIdentifier.from(SessionForwardingMessage.CHANNEL);

    private final Logger logger;
    private final VelocityPlayerSessions sessions;

    @Inject
    public SessionForwardingListener(Logger logger, VelocityPlayerSessions sessions) {
        this.logger = logger;
        this.sessions = sessions;
    }

    @Subscribe
    public void onServerConnected(ServerConnectedEvent event) {
        sessions.credentialOrStart(event.getPlayer())
                .thenAccept(credential -> event.getServer().sendPluginMessage(
                        CHANNEL,
                        SessionForwardingMessage.encode(event.getPlayer().getUniqueId(), credential)
                ))
                .exceptionally(exception -> {
                    logger.warn(
                            "Failed to forward Inferris network session for {} to backend {}.",
                            event.getPlayer().getUsername(),
                            event.getServer().getServerInfo().getName(),
                            exception
                    );
                    return null;
                });
    }
}
