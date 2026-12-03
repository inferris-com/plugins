package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.google.gson.JsonParser;
import com.inferris.common.rest.InferrisApiException;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.service.DirectMessageService;
import com.inferris.common.service.PlayerService;
import com.inferris.velocity.runtime.VelocityPlayerSessions;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.TextDecoration;
import org.slf4j.Logger;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public final class DirectMessageCommand implements SimpleCommand {
    private static final int PAGE_SIZE = 8;
    private final DirectMessageService messages;
    private final PlayerService players;
    private final VelocityPlayerSessions sessions;
    private final VelocityTaskExecutor executor;
    private final Logger logger;

    @Inject
    public DirectMessageCommand(DirectMessageService messages, PlayerService players, VelocityPlayerSessions sessions,
                                VelocityTaskExecutor executor, Logger logger) {
        this.messages = messages;
        this.players = players;
        this.sessions = sessions;
        this.executor = executor;
        this.logger = logger;
    }

    @Override
    public void execute(Invocation invocation) {
        if (!(invocation.source() instanceof Player player)) {
            invocation.source().sendMessage(Component.text("Only players can use direct messaging."));
            return;
        }
        String alias = invocation.alias().toLowerCase(Locale.ROOT);
        String[] args = invocation.arguments();
        boolean reply = alias.equals("reply") || alias.equals("r");
        boolean settings = alias.equals("messages");
        boolean ignore = alias.equals("ignore") || alias.equals("unignore");
        if ((!settings && !ignore && args.length < (reply ? 1 : 2)) || (ignore && args.length != 1)) {
            player.sendMessage(Component.text("Usage: /" + (reply ? "reply <message>" : ignore ? alias + " <player>" : "msg <player> <message>"), CommandStyle.MUTED));
            return;
        }
        sessions.credentialOrStart(player)
                .thenCompose(credential -> {
                    if (settings) return settings(credential, args);
                    if (ignore) return resolve(args[0]).thenCompose(target -> messages.setIgnore(credential, target, alias.equals("ignore"))
                            .thenApply(ignored -> Component.text(alias.equals("ignore") ? "Player ignored." : "Player no longer ignored.", CommandStyle.TEXT)));
                    String message = String.join(" ", Arrays.copyOfRange(args, reply ? 0 : 1, args.length)).trim();
                    if (message.isBlank() || message.length() > 1000) return CompletableFuture.completedFuture(Component.text("Messages must contain 1–1,000 characters.", CommandStyle.WARN));
                    var target = reply ? CompletableFuture.<UUID>completedFuture(null) : resolve(args[0]);
                    return target.thenCompose(id -> messages.send(credential, UUID.randomUUID(), id, message))
                            .thenApply(result -> switch (result.delivery()) {
                                case DELIVERED -> DirectMessageRenderer.message(false, result.recipientPlayerId(), result.recipientUsername(), message);
                                case BLOCKED -> Component.text("Your message was blocked by moderation.", CommandStyle.WARN);
                                case UNCONFIRMED -> Component.text("Message delivery could not be confirmed.", CommandStyle.WARN);
                            });
                })
                .thenAcceptAsync(view -> { if (player.isActive()) player.sendMessage(view); }, executor)
                .exceptionallyAsync(error -> {
                    logger.debug("Direct messaging request failed for player {}.", player.getUniqueId());
                    if (player.isActive()) player.sendMessage(Component.text(friendlyError(error), CommandStyle.BAD));
                    return null;
                }, executor);
    }

    private CompletableFuture<UUID> resolve(String target) {
        try { return CompletableFuture.completedFuture(UUID.fromString(target)); }
        catch (IllegalArgumentException ignored) {
            return players.listPlayers(Map.of("username", target, "limit", "25"))
                    .thenCompose(rows -> rows.stream().filter(row -> row.username().equalsIgnoreCase(target)).findFirst()
                            .map(row -> CompletableFuture.completedFuture(row.id()))
                            .orElseGet(() -> CompletableFuture.failedFuture(new IllegalArgumentException("That player is unavailable for direct messages."))));
        }
    }

    private CompletableFuture<Component> settings(ActorCredential credential, String[] args) {
        if (args.length == 0) return messages.preferences(credential).thenApply(DirectMessageCommand::preferences);
        if (args.length == 1 && !args[0].equalsIgnoreCase("ignores")) {
            try {
                var policy = DirectMessageService.Policy.valueOf(args[0].toUpperCase(Locale.ROOT));
                return messages.setPreferences(credential, policy).thenApply(DirectMessageCommand::preferences);
            } catch (IllegalArgumentException ignored) {}
        }
        if (args.length <= 2 && args[0].equalsIgnoreCase("ignores")) {
            try {
                int page = args.length == 1 ? 1 : Integer.parseInt(args[1]);
                if (page < 1 || page > Integer.MAX_VALUE / PAGE_SIZE) throw new NumberFormatException();
                return messages.ignores(credential, PAGE_SIZE + 1, (page - 1) * PAGE_SIZE)
                        .thenApply(rows -> renderIgnores(rows, page));
            } catch (NumberFormatException ignored) {}
        }
        return CompletableFuture.completedFuture(Component.text("Usage: /messages [everyone|friends|nobody|ignores [page]]", CommandStyle.MUTED));
    }

    static Component preferences(DirectMessageService.Policy current) {
        var lines = new ArrayList<Component>();
        lines.add(Component.text("Direct messages", CommandStyle.TEXT, TextDecoration.BOLD));
        lines.add(Component.text("Who can message you?", CommandStyle.MUTED));
        for (var policy : DirectMessageService.Policy.values()) {
            String label = switch (policy) { case EVERYONE -> "Everyone"; case FRIENDS -> "Friends only"; case NOBODY -> "Nobody"; };
            lines.add(Component.text((policy == current ? "● " : "○ ") + label, policy == current ? CommandStyle.GOOD : CommandStyle.TEXT)
                    .clickEvent(ClickEvent.runCommand("/messages " + policy.name().toLowerCase(Locale.ROOT)))
                    .hoverEvent(Component.text("Set incoming message policy", CommandStyle.MUTED)));
        }
        lines.add(Component.empty());
        lines.add(Component.text("View ignored players", CommandStyle.MUTED).clickEvent(ClickEvent.runCommand("/messages ignores")));
        return CommandStyle.lines(lines);
    }

    static Component renderIgnores(List<DirectMessageService.IgnoredPlayer> rows, int page) {
        var lines = new ArrayList<Component>();
        lines.add(Component.text("Ignored players", CommandStyle.TEXT, TextDecoration.BOLD));
        if (rows.isEmpty()) lines.add(Component.text("No ignored players on this page.", CommandStyle.MUTED));
        rows.stream().limit(PAGE_SIZE).forEach(row -> lines.add(Component.text(row.username() + " ", CommandStyle.TEXT)
                .append(Component.text("[Unignore]", CommandStyle.MUTED)
                        .clickEvent(ClickEvent.suggestCommand("/unignore " + row.playerId())))));
        var nav = Component.text();
        if (page > 1) nav.append(Component.text("‹ Previous  ", CommandStyle.MUTED).clickEvent(ClickEvent.runCommand("/messages ignores " + (page - 1))));
        nav.append(Component.text("Page " + page, CommandStyle.MUTED));
        if (rows.size() > PAGE_SIZE) nav.append(Component.text("  Next ›", CommandStyle.MUTED).clickEvent(ClickEvent.runCommand("/messages ignores " + (page + 1))));
        lines.add(nav.build());
        return CommandStyle.lines(lines);
    }

    static String friendlyError(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) cause = cause.getCause();
        if (cause instanceof InferrisApiException api) {
            if (api.statusCode() == 401) return "Your session expired. Please reconnect.";
            if (api.statusCode() == 429) return "You're sending messages too quickly.";
            try {
                String code = JsonParser.parseString(api.errorBody()).getAsJsonObject().getAsJsonObject("error").get("code").getAsString();
                return switch (code) {
                    case "DIRECT_NO_CORRESPONDENT" -> "You have nobody to reply to yet.";
                    case "DIRECT_MUTED" -> "You cannot send messages while muted or banned.";
                    case "DIRECT_SELF" -> "You cannot perform this action on yourself.";
                    case "DIRECT_RECIPIENT_UNAVAILABLE" -> "That player is unavailable for direct messages.";
                    case "DIRECT_SESSION_UNAVAILABLE" -> "Your network session is unavailable. Please reconnect.";
                    default -> "Direct messaging is temporarily unavailable.";
                };
            } catch (RuntimeException ignored) {}
        }
        if (cause instanceof IllegalArgumentException) return "That player is unavailable for direct messages.";
        return "Direct messaging is temporarily unavailable.";
    }

    @Override
    public List<String> suggest(Invocation invocation) {
        // Do not expose online player presence or vanished players through tab completion.
        if (!invocation.alias().equalsIgnoreCase("messages") || invocation.arguments().length > 1) return List.of();
        String prefix = invocation.arguments().length == 0 ? "" : invocation.arguments()[0].toLowerCase(Locale.ROOT);
        return List.of("everyone", "friends", "nobody", "ignores").stream().filter(value -> value.startsWith(prefix)).toList();
    }
}
