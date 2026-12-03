package com.inferris.velocity.runtime;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.inferris.common.redis.RedisEventBus;
import com.inferris.common.redis.RedisSubscription;
import com.inferris.common.service.VanishService;
import com.inferris.velocity.di.InferrisPlugin;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyPingEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.ServerPing;
import com.velocitypowered.api.scheduler.ScheduledTask;
import org.slf4j.Logger;

import java.util.concurrent.TimeUnit;

@Singleton
public final class VelocityVanishRuntime implements AutoCloseable {
    private final Object plugin;
    private final ProxyServer proxy;
    private final VanishService vanish;
    private final RedisEventBus bus;
    private final Logger logger;
    private ScheduledTask timer;
    private RedisSubscription subscription;
    private volatile boolean active;

    @Inject
    public VelocityVanishRuntime(@InferrisPlugin Object plugin, ProxyServer proxy, VanishService vanish,
                                 RedisEventBus bus, Logger logger) {
        this.plugin = plugin;
        this.proxy = proxy;
        this.vanish = vanish;
        this.bus = bus;
        this.logger = logger;
    }

    public void start() {
        active = true;
        subscription = vanish.subscribe(bus, this::refresh);
        timer = proxy.getScheduler().buildTask(plugin, this::refresh).repeat(5, TimeUnit.SECONDS).schedule();
        refresh();
    }

    private void refresh() {
        if (!active) return;
        vanish.refresh().exceptionally(error -> {
            logger.warn("Could not reconcile vanished players.", error);
            return null;
        });
    }

    @Subscribe
    public void onLogin(PostLoginEvent event) {
        refresh();
    }

    @Subscribe
    public void onPing(ProxyPingEvent event) {
        ServerPing ping = event.getPing();
        if (ping.getPlayers().isEmpty()) return;
        var info = ping.getPlayers().get();
        int visible = (int) proxy.getAllPlayers().stream()
                .filter(player -> vanish.isPubliclyVisible(player.getUniqueId())).count();
        var samples = info.getSample().stream().filter(sample -> vanish.isPubliclyVisible(sample.getId()))
                .toArray(ServerPing.SamplePlayer[]::new);
        event.setPing(ping.asBuilder().onlinePlayers(visible).samplePlayers(samples).build());
    }

    @Override
    public void close() {
        active = false;
        if (timer != null) timer.cancel();
        if (subscription != null) subscription.close();
    }
}
