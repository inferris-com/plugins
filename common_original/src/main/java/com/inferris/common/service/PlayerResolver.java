package com.inferris.common.service;

import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerSummary;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public final class PlayerResolver {
    private PlayerResolver() {
    }

    public static CompletableFuture<UUID> resolvePlayerId(
            PlayerService players,
            OnlinePlayerLookup onlinePlayers,
            String target
    ) {
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(onlinePlayers, "onlinePlayers");
        String normalizedTarget = normalizeTarget(target);

        Optional<UUID> onlinePlayerId = onlinePlayers.findOnlinePlayerId(normalizedTarget);
        if (onlinePlayerId.isPresent()) {
            return players.getPlayerByMojangId(onlinePlayerId.get()).thenApply(InferrisPlayer::id);
        }

        try {
            return CompletableFuture.completedFuture(UUID.fromString(normalizedTarget));
        } catch (IllegalArgumentException ignored) {
            return players.listPlayers(Map.of("username", normalizedTarget, "limit", "25"))
                    .thenApply(matches -> selectMatch(normalizedTarget, matches).id());
        }
    }

    static PlayerSummary selectMatch(
            String target,
            List<PlayerSummary> matches
    ) {
        if (matches.isEmpty()) {
            throw new IllegalArgumentException("Unknown player '" + target + "'.");
        }

        return matches.stream()
                .filter(player -> player.username().equalsIgnoreCase(target))
                .findFirst()
                .orElseGet(() -> firstPartialMatch(target, matches));
    }

    private static PlayerSummary firstPartialMatch(
            String target,
            List<PlayerSummary> matches
    ) {
        if (matches.size() == 1) {
            return matches.getFirst();
        }

        String names = matches.stream()
                .limit(5)
                .map(PlayerSummary::username)
                .collect(Collectors.joining(", "));
        throw new IllegalArgumentException("Ambiguous player '" + target + "'. Matches: " + names + ".");
    }

    private static String normalizeTarget(String target) {
        if (target == null || target.isBlank()) {
            throw new IllegalArgumentException("Player target cannot be blank.");
        }
        return target.trim();
    }

    @FunctionalInterface
    public interface OnlinePlayerLookup {
        Optional<UUID> findOnlinePlayerId(String target);
    }
}
