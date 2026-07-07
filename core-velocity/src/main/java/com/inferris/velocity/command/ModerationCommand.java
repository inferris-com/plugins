package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.inferris.common.domain.punishment.Punishment;
import com.inferris.common.domain.server.InferrisServer;
import com.inferris.common.rest.InferrisApiException;
import com.inferris.common.rest.domain.ActorSubject;
import com.inferris.common.rest.generated.dto.CreatePunishmentRequest;
import com.inferris.common.rest.generated.dto.RevokePunishmentRequest;
import com.inferris.common.service.ActorService;
import com.inferris.common.service.PlayerResolver;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.PunishmentService;
import com.inferris.common.service.ServerService;
import com.inferris.velocity.config.InferrisVelocityConfig;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ModerationCommand implements SimpleCommand {
    private final Logger logger;
    private final ProxyServer proxy;
    private final InferrisVelocityConfig config;
    private final VelocityCommandAccess access;
    private final ActorService actors;
    private final PlayerService players;
    private final PunishmentService punishments;
    private final ServerService servers;
    private final VelocityTaskExecutor executor;

    @Inject
    public ModerationCommand(
            Logger logger,
            ProxyServer proxy,
            InferrisVelocityConfig config,
            VelocityCommandAccess access,
            ActorService actors,
            PlayerService players,
            PunishmentService punishments,
            ServerService servers,
            VelocityTaskExecutor executor
    ) {
        this.logger = logger;
        this.proxy = proxy;
        this.config = config;
        this.access = access;
        this.actors = actors;
        this.players = players;
        this.punishments = punishments;
        this.servers = servers;
        this.executor = executor;
    }

    @Override
    public void execute(Invocation invocation) {
        String command = invocation.alias().toLowerCase(Locale.ROOT);
        switch (command) {
            case "ban", "mute", "warn", "kick" -> punish(invocation, command);
            case "unban" -> revokeActive(invocation, "ban");
            case "unmute" -> revokeActive(invocation, "mute");
            case "infractions" -> listInfractions(invocation);
            case "infraction" -> getInfraction(invocation);
            default -> invocation.source().sendMessage(Component.text("Unknown moderation command."));
        }
    }

    private void punish(Invocation invocation, String type) {
        String permission = switch (type) {
            case "ban" -> "moderation.punish.ban";
            case "mute" -> "moderation.punish.mute";
            case "warn" -> "moderation.punish.warn";
            case "kick" -> "moderation.punish.kick";
            default -> "moderation.infraction.read";
        };
        String[] args = invocation.arguments();
        if (args.length < 1) {
            invocation.source().sendMessage(Component.text("Usage: /" + type + " <player> [--expires <duration>] [--silent] [--reason <reason...>]"));
            return;
        }

        access.require(invocation.source(), permission)
                .thenCompose(authorized -> {
                    if (authorized == null) {
                        return CompletableFuture.completedFuture(null);
                    }
                    ParsedPunishment parsed = parsePunishment(args);
                    if (parsed.reason().isBlank()) {
                        parsed = new ParsedPunishment(parsed.target(), "No reason provided.", parsed.silent(), parsed.endsAtMs());
                    }
                    ParsedPunishment finalParsed = parsed;
                    return resolveTargetActor(finalParsed.target())
                            .thenCompose(targetSubject -> currentServerId().thenCompose(serverId ->
                                    punishments.createPunishment(
                                            authorized.credential(),
                                            new CreatePunishmentRequest()
                                                    .subjectActorId(targetSubject.actorId().map(UUID::toString).orElse(null))
                                                    .subjectPlayerId(targetSubject.playerId().map(UUID::toString).orElse(null))
                                                    .serverOriginId(serverId.toString())
                                                    .type(CreatePunishmentRequest.TypeEnum.fromValue(type))
                                                    .reason(finalParsed.reason())
                                                    .isSilent(finalParsed.silent())
                                                    .endsAtMs(finalParsed.endsAtMs())
                                    )))
                            .thenApply(punishment -> {
                                invocation.source().sendMessage(Component.text("Created " + type + " infraction " + punishment.id() + "."));
                                return punishment;
                            });
                })
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to run /{}.", type, exception);
                    invocation.source().sendMessage(Component.text("Failed to create infraction: " + rootMessage(exception)));
                    return null;
                }, executor);
    }

    private void revokeActive(Invocation invocation, String type) {
        String[] args = invocation.arguments();
        if (args.length < 1) {
            invocation.source().sendMessage(Component.text("Usage: /un" + type + " <player> [reason...]"));
            return;
        }

        access.require(invocation.source(), "moderation.punish.revoke")
                .thenCompose(authorized -> {
                    if (authorized == null) {
                        return CompletableFuture.completedFuture(null);
                    }
                    String reason = args.length > 1 ? String.join(" ", List.of(args).subList(1, args.length)) : null;
                    return resolvePlayerId(args[0])
                            .thenCompose(playerId -> punishments.getActivePunishmentByPlayer(playerId, type))
                            .thenCompose(active -> active
                                    .map(punishment -> punishments.revokePunishment(
                                            authorized.credential(),
                                            punishment.id(),
                                            new RevokePunishmentRequest().reason(reason)
                                    ))
                                    .orElseGet(() -> {
                                        invocation.source().sendMessage(Component.text("No active " + type + " found."));
                                        return CompletableFuture.completedFuture(null);
                                    }))
                            .thenApply(revoked -> {
                                if (revoked != null) {
                                    invocation.source().sendMessage(Component.text("Revoked " + type + " " + revoked.id() + "."));
                                }
                                return revoked;
                            });
                })
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to revoke active {}.", type, exception);
                    invocation.source().sendMessage(Component.text("Failed to revoke " + type + ": " + rootMessage(exception)));
                    return null;
                }, executor);
    }

    private void listInfractions(Invocation invocation) {
        access.require(invocation.source(), "moderation.infraction.read")
                .thenCompose(authorized -> {
                    if (authorized == null) {
                        return CompletableFuture.completedFuture(null);
                    }
                    Map<String, String> query = parseQuery(invocation.arguments());
                    query.putIfAbsent("limit", "10");
                    return punishments.listPunishments(query);
                })
                .thenAcceptAsync(rows -> {
                    if (rows == null) {
                        return;
                    }
                    if (rows.isEmpty()) {
                        invocation.source().sendMessage(Component.text("No infractions found."));
                        return;
                    }
                    invocation.source().sendMessage(Component.text("Infractions:"));
                    for (Punishment row : rows) {
                        invocation.source().sendMessage(Component.text("#" + row.id() + " " + row.type() + " active=" + row.isActive() + " reason=" + value(row.reason())));
                    }
                }, executor)
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to list infractions.", exception);
                    invocation.source().sendMessage(Component.text("Failed to list infractions: " + rootMessage(exception)));
                    return null;
                }, executor);
    }

    private void getInfraction(Invocation invocation) {
        if (invocation.arguments().length != 1) {
            invocation.source().sendMessage(Component.text("Usage: /infraction <id>"));
            return;
        }
        access.require(invocation.source(), "moderation.infraction.read")
                .thenCompose(authorized -> authorized == null
                        ? CompletableFuture.completedFuture(null)
                        : punishments.getPunishment(UUID.fromString(invocation.arguments()[0])))
                .thenAcceptAsync(row -> {
                    if (row == null) {
                        return;
                    }
                    invocation.source().sendMessage(Component.text("Infraction " + row.id()));
                    invocation.source().sendMessage(Component.text("Type: " + row.type() + " active=" + row.isActive() + " silent=" + row.isSilent()));
                    invocation.source().sendMessage(Component.text("Reason: " + value(row.reason())));
                    invocation.source().sendMessage(Component.text("Ends: " + value(row.endsAtMs()) + " lifted=" + value(row.liftedCause())));
                }, executor)
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to fetch infraction.", exception);
                    invocation.source().sendMessage(Component.text("Failed to fetch infraction: " + rootMessage(exception)));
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

    private CompletableFuture<ActorSubject> resolveTargetActor(String target) {
        return resolvePlayerId(target)
                .thenCompose(playerId -> actors.getActorByPlayer(playerId)
                        .thenApply(actor -> (ActorSubject) ActorSubject.actor(actor.id()))
                        .exceptionally(exception -> {
                            if (isNotFound(exception)) {
                                throw new IllegalArgumentException("Target player '" + target + "' has no Inferris actor.");
                            }
                            throw new java.util.concurrent.CompletionException(exception);
                        }));
    }

    private CompletableFuture<UUID> currentServerId() {
        return servers.getServerByName(config.serverName()).thenApply(InferrisServer::id);
    }

    private static ParsedPunishment parsePunishment(String[] args) {
        String target = args[0].trim();
        boolean silent = false;
        String expiresAt = null;
        StringBuilder reason = new StringBuilder();
        for (int i = 1; i < args.length; i++) {
            String arg = args[i];
            if ("--silent".equals(arg)) {
                silent = true;
            } else if (("--expires".equals(arg) || "-e".equals(arg)) && i + 1 < args.length) {
                expiresAt = Long.toString(System.currentTimeMillis() + parseDurationMillis(args[++i]));
            } else if ("--reason".equals(arg) && i + 1 < args.length) {
                while (++i < args.length) {
                    if (!reason.isEmpty()) reason.append(' ');
                    reason.append(args[i]);
                }
            } else {
                if (!reason.isEmpty()) reason.append(' ');
                reason.append(arg);
            }
        }
        return new ParsedPunishment(target, boundedReason(reason.toString()), silent, expiresAt);
    }

    private static String boundedReason(String reason) {
        String trimmed = reason.trim();
        if (trimmed.length() <= 100) {
            return trimmed;
        }
        return trimmed.substring(0, 100);
    }

    private static Map<String, String> parseQuery(String[] args) {
        Map<String, String> query = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.startsWith("--") && i + 1 < args.length) {
                query.put(arg.substring(2), args[++i]);
            }
        }
        return query;
    }

    private static long parseDurationMillis(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Duration cannot be blank.");
        }
        char suffix = Character.toLowerCase(value.charAt(value.length() - 1));
        long amount = Long.parseLong(Character.isDigit(suffix) ? value : value.substring(0, value.length() - 1));
        return switch (suffix) {
            case 's' -> Duration.ofSeconds(amount).toMillis();
            case 'm' -> Duration.ofMinutes(amount).toMillis();
            case 'h' -> Duration.ofHours(amount).toMillis();
            case 'd' -> Duration.ofDays(amount).toMillis();
            default -> Duration.ofMinutes(amount).toMillis();
        };
    }

    private static String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage();
    }

    private static boolean isNotFound(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof InferrisApiException apiException) {
                return apiException.statusCode() == 404;
            }
            current = current.getCause();
        }
        return false;
    }

    private static String value(Object value) {
        return value == null ? "-" : value.toString();
    }

    private record ParsedPunishment(String target, String reason, boolean silent, String endsAtMs) {
    }
}
