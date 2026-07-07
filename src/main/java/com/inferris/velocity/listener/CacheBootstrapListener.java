package com.inferris.velocity.listener;

import com.google.inject.Inject;
import com.inferris.common.service.CacheBootstrapper;
import com.inferris.velocity.di.InferrisPlugin;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.proxy.ProxyServer;
import org.slf4j.Logger;

public class CacheBootstrapListener {
    private final Object plugin;
    private final ProxyServer proxy;
    private final Logger logger;
    private final CacheBootstrapper bootstrapper;
    private final VelocityTaskExecutor executor;

    @Inject
    public CacheBootstrapListener(
            @InferrisPlugin Object plugin,
            ProxyServer proxy,
            Logger logger,
            CacheBootstrapper bootstrapper,
            VelocityTaskExecutor executor
    ) {
        this.plugin = plugin;
        this.proxy = proxy;
        this.logger = logger;
        this.bootstrapper = bootstrapper;
        this.executor = executor;
    }

    @Subscribe
    public void onProxyInitialize(ProxyInitializeEvent event) {
        bootstrapper.warmAsync()
                .thenAcceptAsync(
                        report -> logger.info(
                                "Inferris startup cache warmup finished with {} entries.",
                                report.totalEntries()
                        ),
                        executor
                )
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to warm Inferris startup caches.", exception);
                    return null;
                }, executor);
    }
}
