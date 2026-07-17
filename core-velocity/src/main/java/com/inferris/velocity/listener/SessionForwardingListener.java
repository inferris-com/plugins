package com.inferris.velocity.listener;

import com.google.inject.Inject;
import com.inferris.velocity.di.InferrisPlugin;
import com.inferris.velocity.runtime.VelocityPlayerSessions;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.proxy.ProxyServer;
import org.slf4j.Logger;

import java.util.concurrent.TimeUnit;

public class SessionForwardingListener {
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
        reportWhenConnected(event, 1);
    }

    private void reportWhenConnected(ServerPostConnectEvent event, int attempt) {
        event.getPlayer().getCurrentServer().ifPresentOrElse(
                connection -> sessions.connectBackend(event.getPlayer(), connection.getServer())
                        .thenRun(() -> logger.debug(
                                "Reported Inferris backend connection for {} to {}.",
                                event.getPlayer().getUsername(),
                                connection.getServerInfo().getName()
                        ))
                        .exceptionally(exception -> {
                            logger.warn(
                                    "Failed to report Inferris backend connection for {}.",
                                    event.getPlayer().getUsername(),
                                    exception
                            );
                            return null;
                        }),
                () -> retryOrWarn(event, attempt)
        );
    }

    private void retryOrWarn(ServerPostConnectEvent event, int attempt) {
        if (attempt >= MAX_ATTEMPTS) {
            logger.warn(
                    "Failed to observe backend connection for {} after {} attempts; backend session will not be reported.",
                    event.getPlayer().getUsername(),
                    attempt
            );
            return;
        }

        proxy.getScheduler()
                .buildTask(plugin, () -> reportWhenConnected(event, attempt + 1))
                .delay(RETRY_DELAY_MILLIS, TimeUnit.MILLISECONDS)
                .schedule();
    }
}
