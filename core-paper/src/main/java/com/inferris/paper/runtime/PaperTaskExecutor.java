package com.inferris.paper.runtime;

import com.inferris.paper.InferrisPaperPlugin;

import java.util.Objects;
import java.util.concurrent.Executor;

public class PaperTaskExecutor implements Executor {
    private final InferrisPaperPlugin plugin;

    public PaperTaskExecutor(InferrisPaperPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    @Override
    public void execute(Runnable command) {
        plugin.getServer().getScheduler().runTask(plugin, command);
    }
}
