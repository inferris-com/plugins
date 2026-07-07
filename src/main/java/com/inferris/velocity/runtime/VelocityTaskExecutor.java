package com.inferris.velocity.runtime;

import com.velocitypowered.api.proxy.ProxyServer;

import java.util.Objects;
import java.util.concurrent.Executor;

public class VelocityTaskExecutor implements Executor {
    private final Object plugin;
    private final ProxyServer proxy;

    public VelocityTaskExecutor(Object plugin, ProxyServer proxy) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.proxy = Objects.requireNonNull(proxy, "proxy");
    }

    @Override
    public void execute(Runnable command) {
        proxy.getScheduler().buildTask(plugin, command).schedule();
    }
}
