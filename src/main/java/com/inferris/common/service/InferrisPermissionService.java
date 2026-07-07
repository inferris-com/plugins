package com.inferris.common.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.permission.PermissionNode;
import com.inferris.common.domain.permission.PermissionRule;
import com.inferris.common.domain.player.InferrisPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class InferrisPermissionService {
    private final PlayerService players;
    private final PermissionService permissions;
    private final CatalogService catalog;
    private final Cache<UUID, Set<String>> effectivePermissionsByPlayer;

    public InferrisPermissionService(
            PlayerService players,
            PermissionService permissions,
            CatalogService catalog,
            CacheSettings cacheSettings
    ) {
        this.players = Objects.requireNonNull(players, "players");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(cacheSettings, "cacheSettings");
        this.effectivePermissionsByPlayer = Caffeine.newBuilder()
                .expireAfterWrite(cacheSettings.permissionTtl())
                .build();
    }

    public CompletableFuture<Set<String>> refresh(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return players.getPlayer(playerId)
                .thenCompose(this::calculateEffectivePermissions)
                .thenApply(effectivePermissions -> {
                    Set<String> immutable = Set.copyOf(effectivePermissions);
                    effectivePermissionsByPlayer.put(playerId, immutable);
                    return immutable;
                });
    }

    public Optional<Set<String>> cachedPermissions(UUID playerId) {
        return Optional.ofNullable(effectivePermissionsByPlayer.getIfPresent(playerId));
    }

    public boolean hasCachedPermission(UUID playerId, String permissionKey) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(permissionKey, "permissionKey");

        Set<String> effectivePermissions = effectivePermissionsByPlayer.getIfPresent(playerId);
        return effectivePermissions != null && matchesAny(permissionKey, effectivePermissions);
    }

    public void invalidate(UUID playerId) {
        effectivePermissionsByPlayer.invalidate(playerId);
    }

    public void invalidateAll() {
        effectivePermissionsByPlayer.invalidateAll();
    }

    private CompletableFuture<Set<String>> calculateEffectivePermissions(InferrisPlayer player) {
        return permissions.listPermissions(false, null).thenCompose(permissionNodes -> {
            List<PermissionNode> activeNodes = permissionNodes.stream()
                    .filter(PermissionNode::isActive)
                    .toList();
            List<CompletableFuture<List<PermissionRule>>> ruleFutures = activeNodes.stream()
                    .map(node -> permissions.listRules(node.key()))
                    .toList();

            CompletableFuture<List<Rank>> ranksFuture = catalog.listActiveRanks();

            return CompletableFuture.allOf(
                            CompletableFuture.allOf(ruleFutures.toArray(CompletableFuture[]::new)),
                            ranksFuture
                    )
                    .thenApply(_ignored -> {
                        Map<String, List<PermissionRule>> rulesByPermissionKey = new HashMap<>();
                        for (int i = 0; i < activeNodes.size(); i++) {
                            rulesByPermissionKey.put(activeNodes.get(i).key(), ruleFutures.get(i).join());
                        }
                        return effectivePermissions(player, activeNodes, rulesByPermissionKey, ranksFuture.join());
                    });
        });
    }

    static Set<String> effectivePermissions(
            InferrisPlayer player,
            List<PermissionNode> permissionNodes,
            Map<String, List<PermissionRule>> rulesByPermissionKey,
            List<Rank> ranks
    ) {
        Set<String> effectivePermissions = new HashSet<>();
        for (PermissionNode permissionNode : permissionNodes) {
            if (ServerAccessEvaluator.hasAllowingPermissionRule(
                    player,
                    permissionNode.key(),
                    permissionNodes,
                    rulesByPermissionKey,
                    ranks
            )) {
                effectivePermissions.add(permissionNode.key());
            }
        }
        return effectivePermissions;
    }

    static boolean matchesAny(String requiredPermissionKey, Set<String> effectivePermissions) {
        return effectivePermissions.stream()
                .anyMatch(permissionKey -> permissionKey.equals(requiredPermissionKey)
                        || (permissionKey.endsWith("*")
                        && requiredPermissionKey.startsWith(permissionKey.substring(0, permissionKey.length() - 1))));
    }
}
