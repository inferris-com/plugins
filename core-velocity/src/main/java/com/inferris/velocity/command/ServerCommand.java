package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.inferris.common.domain.server.InferrisServer;
import com.inferris.common.domain.server.ServerAccessPolicy;
import com.inferris.common.domain.server.ServerAvailability;
import com.inferris.common.domain.server.ServerStatus;
import com.inferris.common.domain.server.ServerLockdown;
import com.inferris.common.service.ServerService;
import com.inferris.common.service.ServerMetricsService;
import com.inferris.common.service.PermissionService;
import com.inferris.velocity.config.InferrisVelocityConfig;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.command.SimpleCommand;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextDecoration;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ServerCommand implements SimpleCommand {
    private final Logger logger;
    private final InferrisVelocityConfig config;
    private final VelocityCommandAccess access;
    private final ServerService servers;
    private final ServerMetricsService metrics;
    private final PermissionService permissions;
    private final VelocityTaskExecutor executor;

    @Inject
    public ServerCommand(
            Logger logger,
            InferrisVelocityConfig config,
            VelocityCommandAccess access,
            ServerService servers,
            ServerMetricsService metrics,
            PermissionService permissions,
            VelocityTaskExecutor executor
    ) {
        this.logger = logger;
        this.config = config;
        this.access = access;
        this.servers = servers;
        this.metrics = metrics;
        this.permissions = permissions;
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
                .thenCompose(authorized -> {
                    if (authorized == null) return CompletableFuture.<Component>completedFuture(null);
                    var availability = availability();
                    return servers.listServers().thenCombine(availability, ServerCommand::renderNetwork);
                })
                .thenAcceptAsync(view -> {
                    if (view != null) invocation.source().sendMessage(view);
                }, executor)
                .exceptionallyAsync(exception -> fail(invocation, "list network servers", exception), executor);
    }

    static Component renderNetwork(List<InferrisServer> registered, Map<UUID, ServerStatus> availability) {
        List<InferrisServer> sorted = registered.stream()
                .sorted(Comparator.comparing(InferrisServer::environment).thenComparing(InferrisServer::name))
                .toList();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.text("Network", CommandStyle.TEXT, TextDecoration.BOLD));
        long online = sorted.stream().filter(server -> availability.getOrDefault(server.id(), ServerStatus.UNKNOWN).availability() == ServerAvailability.ONLINE).count();
        boolean uncertain = sorted.stream().anyMatch(server -> {
            var state = availability.getOrDefault(server.id(), ServerStatus.UNKNOWN).availability();
            return state == ServerAvailability.UNKNOWN || state == ServerAvailability.STALE;
        });
        lines.add(Component.text(online + " / " + sorted.size() + " online" + (uncertain ? " (some unconfirmed)" : ""), CommandStyle.MUTED));
        String environment = null;
        for (InferrisServer server : sorted) {
            if (!server.environment().equals(environment)) {
                environment = server.environment();
                lines.add(Component.empty());
                lines.add(Component.text(environment.substring(0, 1).toUpperCase(java.util.Locale.ROOT)
                        + environment.substring(1), CommandStyle.MUTED));
            }
            lines.add(networkEntry(server, availability.getOrDefault(server.id(), ServerStatus.UNKNOWN)));
        }
        if (!sorted.isEmpty()) {
            lines.add(Component.empty());
            lines.add(Component.text("● Online", CommandStyle.GOOD)
                    .append(Component.text("  ● Offline", CommandStyle.BAD))
                    .append(Component.text("  ● Stale", CommandStyle.WARN))
                    .append(Component.text("  ● Unknown", CommandStyle.MUTED)));
            lines.add(Component.text("Hover for details · Click to inspect", CommandStyle.MUTED));
        }
        return CommandStyle.lines(lines);
    }

    static Component networkEntry(InferrisServer server, ServerStatus status) {
        var availability = status.availability();
        Component hover = CommandStyle.lines(List.of(
                Component.text(server.name(), CommandStyle.TEXT, TextDecoration.BOLD),
                CommandStyle.line("Status", statusText(availability)),
                CommandStyle.line("Type", server.type()),
                CommandStyle.line("Environment", server.environment()),
                CommandStyle.line("Port", server.port() == null ? "Not configured" : server.port()),
                CommandStyle.line("Heartbeat", ProfileRenderer.date(status.lastHeartbeatAtMs(), "Last heartbeat", "Not recorded")),
                Component.empty(),
                Component.text("Click to inspect server", CommandStyle.MUTED)
        ));
        return Component.text()
                .append(Component.text(" ● ", statusColor(availability)))
                .append(Component.text(server.name(), CommandStyle.TEXT))
                .hoverEvent(HoverEvent.showText(hover))
                .clickEvent(ClickEvent.runCommand("/server " + server.id()))
                .build();
    }

    private static String statusText(ServerAvailability availability) {
        return switch (availability) {
            case ONLINE -> "Online";
            case OFFLINE -> "Offline";
            case STALE -> "Stale heartbeat";
            case UNKNOWN -> "Unknown";
        };
    }

    private static net.kyori.adventure.text.format.NamedTextColor statusColor(ServerAvailability availability) {
        return switch (availability) {
            case ONLINE -> CommandStyle.GOOD;
            case OFFLINE -> CommandStyle.BAD;
            case STALE -> CommandStyle.WARN;
            case UNKNOWN -> CommandStyle.MUTED;
        };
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
                    var accessFuture = servers.getAccess(server.id());
                    var lockdownFuture = servers.getActiveLockdown(server.id());
                    var globalFuture = servers.getActiveGlobalLockdown();
                    var statusFuture = availability();
                    var permissionFuture = accessFuture.thenCompose(policy -> {
                        if (policy.requiredPermissionId() == null) return CompletableFuture.<String>completedFuture(null);
                        return permissions.listPermissions(true, null).thenApply(nodes -> nodes.stream()
                                .filter(node -> policy.requiredPermissionId().equals(node.id()))
                                .map(node -> node.key()).findFirst().orElse(null))
                                .exceptionally(error -> null);
                    });
                    return CompletableFuture.allOf(accessFuture, lockdownFuture, globalFuture, statusFuture, permissionFuture)
                            .thenApply(ignored -> renderServer(server, statusFuture.join().getOrDefault(server.id(), ServerStatus.UNKNOWN),
                                    accessFuture.join(), permissionFuture.join(), lockdownFuture.join(), globalFuture.join()));
                })
                .thenAcceptAsync(view -> {
                    if (view != null) invocation.source().sendMessage(view);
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

    private CompletableFuture<Map<UUID, ServerStatus>> availability() {
        return metrics.availability().exceptionally(error -> {
            logger.warn("Could not load network availability.", error);
            return Map.of();
        });
    }

    static Component renderServer(InferrisServer server, ServerStatus status, ServerAccessPolicy access,
                                  String permissionKey, Optional<ServerLockdown> lockdown, Optional<ServerLockdown> global) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.text(server.name(), CommandStyle.TEXT, TextDecoration.BOLD));
        lines.add(Component.text("● " + statusText(status.availability()), statusColor(status.availability())));
        lines.add(Component.empty());
        lines.add(CommandStyle.line("Type", server.type()));
        lines.add(CommandStyle.line("Environment", server.environment()));
        lines.add(CommandStyle.line("Port", server.port() == null ? "Not configured" : server.port()));
        lines.add(CommandStyle.line("Last heartbeat", ProfileRenderer.date(status.lastHeartbeatAtMs(), "Last heartbeat", "Not recorded")));
        lines.add(Component.empty());
        lines.add(CommandStyle.line("Access", switch (access.mode()) {
            case "open" -> "Open";
            case "min_rank" -> "Minimum rank: " + CommandStyle.value(access.requiredRankKey());
            case "permission" -> "Requires permission";
            default -> access.mode().replace('_', ' ');
        }));
        if (access.requiredPermissionId() != null) {
            lines.add(CommandStyle.line("Permission", permissionKey == null
                    ? ProfileRenderer.identifier(access.requiredPermissionId(), "Required permission ID")
                    : Component.text(permissionKey, CommandStyle.TEXT)
                            .clickEvent(ClickEvent.copyToClipboard(permissionKey))
                            .hoverEvent(Component.text("Click to copy permission key", CommandStyle.MUTED))));
        }
        if (access.note() != null && !access.note().isBlank()) lines.add(CommandStyle.line("Note", access.note()));
        if (lockdown.isEmpty() && global.isEmpty()) lines.add(CommandStyle.line("Lockdown", "None"));
        lockdown.ifPresent(value -> addLockdown(lines, "Server lockdown", value));
        global.ifPresent(value -> addLockdown(lines, "Network lockdown", value));
        lines.add(Component.empty());
        lines.add(CommandStyle.line("Server ID", ProfileRenderer.identifier(server.id(), "Internal server ID")));
        lines.add(CommandStyle.line("Registered", ProfileRenderer.date(server.createdAtMs(), "Server registration", "Unknown")));
        lines.add(Component.empty());
        lines.add(Component.text("Back to network", CommandStyle.MUTED).clickEvent(ClickEvent.runCommand("/network"))
                .hoverEvent(Component.text("Open network overview", CommandStyle.TEXT)));
        return CommandStyle.lines(lines);
    }

    private static void addLockdown(List<Component> lines, String title, ServerLockdown lockdown) {
        lines.add(Component.text(title, CommandStyle.WARN, TextDecoration.BOLD));
        lines.add(CommandStyle.line("Minimum rank", lockdown.requiredRankKey()));
        if (lockdown.reason() != null && !lockdown.reason().isBlank()) lines.add(CommandStyle.line("Reason", lockdown.reason()));
        lines.add(CommandStyle.line("Started", ProfileRenderer.date(lockdown.startedAtMs(), "Lockdown start", "Unknown")));
        lines.add(CommandStyle.line("Ends", ProfileRenderer.date(lockdown.endsAtMs(), "Lockdown end", "Indefinite")));
    }

    private Void fail(Invocation invocation, String action, Throwable exception) {
        logger.warn("Failed to {}.", action, exception);
        invocation.source().sendMessage(CommandStyle.error(action, exception));
        return null;
    }

}
