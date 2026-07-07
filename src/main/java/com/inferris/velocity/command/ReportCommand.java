package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.inferris.common.rest.domain.ActorSubject;
import com.inferris.common.rest.dto.report.ReportDto;
import com.inferris.common.service.PlayerResolver;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.ReportService;
import com.inferris.common.service.ServerService;
import com.inferris.velocity.config.InferrisVelocityConfig;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ReportCommand implements SimpleCommand {
    private final Logger logger;
    private final ProxyServer proxy;
    private final InferrisVelocityConfig config;
    private final VelocityCommandAccess access;
    private final PlayerService players;
    private final ReportService reports;
    private final ServerService servers;
    private final VelocityTaskExecutor executor;

    @Inject
    public ReportCommand(
            Logger logger,
            ProxyServer proxy,
            InferrisVelocityConfig config,
            VelocityCommandAccess access,
            PlayerService players,
            ReportService reports,
            ServerService servers,
            VelocityTaskExecutor executor
    ) {
        this.logger = logger;
        this.proxy = proxy;
        this.config = config;
        this.access = access;
        this.players = players;
        this.reports = reports;
        this.servers = servers;
        this.executor = executor;
    }

    @Override
    public void execute(Invocation invocation) {
        String[] args = invocation.arguments();
        if (args.length < 2) {
            invocation.source().sendMessage(Component.text("Usage: /report <player> <reason...>"));
            return;
        }

        access.require(invocation.source(), "reports.create")
                .thenCompose(authorized -> {
                    if (authorized == null) return CompletableFuture.completedFuture(null);
                    String reason = String.join(" ", Arrays.asList(args).subList(1, args.length));
                    return resolvePlayerId(args[0]).thenCompose(subjectId -> currentServerId().thenCompose(serverId ->
                            reports.createReport(ReportDto.CreateReportRequest.forSubjects(
                                    ActorSubject.player(authorized.player().getUniqueId()),
                                    ActorSubject.player(subjectId),
                                    "player_report",
                                    reason,
                                    serverId
                            ))));
                })
                .thenAcceptAsync(report -> {
                    if (report != null) {
                        invocation.source().sendMessage(CommandStyle.lines(List.of(
                                CommandStyle.header("Report Created"),
                                CommandStyle.line("ID", report.id()),
                                CommandStyle.line("Reason", report.reasonDescription()),
                                CommandStyle.line("Status", report.status()),
                                CommandStyle.line("Severity", report.severity()),
                                CommandStyle.line("Server", report.originServerId())
                        )));
                    }
                }, executor)
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to create report.", exception);
                    invocation.source().sendMessage(CommandStyle.error("create report", exception));
                    return null;
                }, executor);
    }

    private CompletableFuture<UUID> resolvePlayerId(String target) {
        return PlayerResolver.resolvePlayerId(
                players,
                playerName -> proxy.getPlayer(playerName).map(com.velocitypowered.api.proxy.Player::getUniqueId),
                target
        );
    }

    private CompletableFuture<UUID> currentServerId() {
        return servers.getServerByName(config.serverName()).thenApply(server -> server.id());
    }

    private static String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) current = current.getCause();
        return current.getMessage();
    }
}
