package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.inferris.common.domain.server.InferrisServer;
import com.inferris.common.domain.server.ServerAccessPolicy;
import com.inferris.common.domain.server.ServerLockdown;
import com.inferris.common.service.ServerService;
import com.inferris.velocity.config.InferrisVelocityConfig;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.command.SimpleCommand;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ServerCommand implements SimpleCommand {
    private final Logger logger;
    private final InferrisVelocityConfig config;
    private final VelocityCommandAccess access;
    private final ServerService servers;
    private final VelocityTaskExecutor executor;

    @Inject
    public ServerCommand(
            Logger logger,
            InferrisVelocityConfig config,
            VelocityCommandAccess access,
            ServerService servers,
            VelocityTaskExecutor executor
    ) {
        this.logger = logger;
        this.config = config;
        this.access = access;
        this.servers = servers;
        this.executor = executor;
    }

    @Override
    public void execute(Invocation invocation) {
        switch (invocation.alias().toLowerCase()) {
            case "network" -> network(invocation);
            case "server" -> server(invocation);
            default -> invocation.source().sendMessage(Component.text("Unknown server command.", CommandStyle.BAD));
        }
    }

    private void network(Invocation invocation) {
        access.require(invocation.source(), "servers.read")
                .thenCompose(authorized -> authorized == null ? CompletableFuture.completedFuture(null) : servers.listServers())
                .thenAcceptAsync(registered -> {
                    if (registered == null) {
                        return;
                    }
                    List<InferrisServer> sorted = registered.stream()
                            .sorted(Comparator.comparing(InferrisServer::environment).thenComparing(InferrisServer::name))
                            .toList();
                    long online = sorted.stream().filter(server -> "online".equals(server.status())).count();
                    List<Component> lines = new ArrayList<>();
                    lines.add(CommandStyle.header("Network"));
                    lines.add(CommandStyle.line("Registered", sorted.size() + " servers, " + online + " online"));
                    for (InferrisServer server : sorted) {
                        lines.add(CommandStyle.bullet(Component.text()
                                .append(statusChip(server.status()))
                                .append(Component.text(" "))
                                .append(Component.text(server.name(), CommandStyle.PRIMARY))
                                .append(Component.text(" "))
                                .append(CommandStyle.chip(server.type(), NamedTextColor.GRAY))
                                .append(Component.text(" "))
                                .append(CommandStyle.chip(server.environment(), NamedTextColor.DARK_AQUA))
                                .append(Component.text(" "))
                                .append(CommandStyle.keyValue("port", server.port()))
                                .append(Component.text(" "))
                                .append(CommandStyle.keyValue("version", server.version()))
                                .build()));
                    }
                    invocation.source().sendMessage(CommandStyle.lines(lines));
                }, executor)
                .exceptionallyAsync(exception -> fail(invocation, "list network servers", exception), executor);
    }

    private void server(Invocation invocation) {
        String[] args = invocation.arguments();
        if (args.length > 1) {
            invocation.source().sendMessage(Component.text("Usage: /server [server-name|server-id]", CommandStyle.WARN));
            return;
        }
        String target = args.length == 0 ? config.serverName() : args[0];
        access.require(invocation.source(), "servers.read")
                .thenCompose(authorized -> authorized == null ? CompletableFuture.completedFuture(null) : resolveServer(target))
                .thenCompose(server -> {
                    if (server == null) {
                        return CompletableFuture.completedFuture(null);
                    }
                    CompletableFuture<ServerAccessPolicy> accessFuture = servers.getAccess(server.id());
                    CompletableFuture<Optional<ServerLockdown>> lockdownFuture = servers.getActiveLockdown(server.id());
                    return CompletableFuture.allOf(accessFuture, lockdownFuture)
                            .thenApply(_ignored -> new ServerView(server, accessFuture.join(), lockdownFuture.join()));
                })
                .thenAcceptAsync(view -> {
                    if (view == null) {
                        return;
                    }
                    InferrisServer server = view.server();
                    List<Component> lines = List.of(
                            CommandStyle.header("Server " + server.name()),
                            CommandStyle.line("ID", server.id()),
                            CommandStyle.line("Type", server.type() + " / " + server.environment()),
                            CommandStyle.line("Status", server.status()),
                            CommandStyle.line("Port", server.port()),
                            CommandStyle.line("Version", server.version()),
                            CommandStyle.line("Last heartbeat", server.lastHeartbeatAtMs()),
                            CommandStyle.line(
                            "Access",
                            view.access().mode() + accessDetail(view.access())
                            ),
                            CommandStyle.line(
                            "Lockdown",
                            view.lockdown().map(lockdown -> lockdown.requiredRankKey() + " - " + lockdown.reason()).orElse("none")
                            )
                    );
                    invocation.source().sendMessage(CommandStyle.lines(lines));
                }, executor)
                .exceptionallyAsync(exception -> fail(invocation, "show server", exception), executor);
    }

    private CompletableFuture<InferrisServer> resolveServer(String target) {
        try {
            return servers.getServer(UUID.fromString(target));
        } catch (IllegalArgumentException ignored) {
            return servers.getServerByName(target);
        }
    }

    private static Component statusChip(String status) {
        return CommandStyle.chip(status, "online".equals(status) ? CommandStyle.GOOD : CommandStyle.BAD);
    }

    private static String accessDetail(ServerAccessPolicy access) {
        if ("min_rank".equals(access.mode())) {
            return " rank=" + CommandStyle.value(access.requiredRankKey());
        }
        if ("permission".equals(access.mode())) {
            return " permission=" + CommandStyle.value(access.requiredPermissionId());
        }
        return access.note() == null ? "" : " note=" + access.note();
    }

    private Void fail(Invocation invocation, String action, Throwable exception) {
        logger.warn("Failed to {}.", action, exception);
        invocation.source().sendMessage(CommandStyle.error(action, exception));
        return null;
    }

    private record ServerView(
            InferrisServer server,
            ServerAccessPolicy access,
            Optional<ServerLockdown> lockdown
    ) {
    }
}
