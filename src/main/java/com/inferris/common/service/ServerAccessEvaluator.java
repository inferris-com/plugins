package com.inferris.common.service;

import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.permission.PermissionNode;
import com.inferris.common.domain.permission.PermissionRule;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerRankSummary;
import com.inferris.common.domain.server.ServerAccessPolicy;
import com.inferris.common.domain.server.ServerLockdown;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ServerAccessEvaluator {
    public static final String LOCKDOWN_BYPASS_PERMISSION = "server.lockdown.bypass";

    private final CatalogService catalog;
    private final PermissionService permissions;

    public ServerAccessEvaluator(CatalogService catalog, PermissionService permissions) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
    }

    public CompletableFuture<AccessDecision> evaluateAccess(
            InferrisPlayer player,
            ServerAccessPolicy access
    ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(access, "access");

        return switch (access.mode()) {
            case "open" -> CompletableFuture.completedFuture(AccessDecision.allow());
            case "permission" -> evaluatePermission(player, access.requiredPermissionId())
                    .thenApply(allowed -> allowed
                            ? AccessDecision.allow()
                            : AccessDecision.denied("You do not have permission to join this server."));
            case "min_rank" -> catalog.listActiveRanks()
                    .thenApply(ranks -> hasMinimumRank(player, access.requiredRankKey(), ranks)
                            ? AccessDecision.allow()
                            : AccessDecision.denied("Your rank is not high enough to join this server."));
            default -> CompletableFuture.completedFuture(AccessDecision.denied("This server is not available."));
        };
    }

    public CompletableFuture<AccessDecision> evaluateLockdown(
            InferrisPlayer player,
            ServerLockdown lockdown
    ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(lockdown, "lockdown");

        CompletableFuture<Boolean> rankBypass = catalog.listActiveRanks()
                .thenApply(ranks -> hasMinimumRank(player, lockdown.requiredRankKey(), ranks));
        CompletableFuture<Boolean> permissionBypass = evaluatePermission(player, LOCKDOWN_BYPASS_PERMISSION);

        return rankBypass.thenCombine(permissionBypass, (hasRank, hasPermission) ->
                hasRank || hasPermission
                        ? AccessDecision.allow()
                        : AccessDecision.denied(lockdown.reason() == null || lockdown.reason().isBlank()
                        ? "This server is under lockdown."
                        : "This server is under lockdown: " + lockdown.reason())
        );
    }

    private CompletableFuture<Boolean> evaluatePermission(InferrisPlayer player, UUID permissionId) {
        if (permissionId == null) {
            return CompletableFuture.completedFuture(false);
        }

        return permissions.listPermissions(false, null).thenCompose(permissionNodes -> {
            String requiredKey = permissionNodes.stream()
                    .filter(permission -> permission.id().equals(permissionId))
                    .map(PermissionNode::key)
                    .findFirst()
                    .orElse(null);

            if (requiredKey == null) {
                return CompletableFuture.completedFuture(false);
            }

            return evaluatePermission(player, requiredKey);
        });
    }

    private CompletableFuture<Boolean> evaluatePermission(InferrisPlayer player, String requiredPermissionKey) {
        return permissions.listPermissions(false, null).thenCompose(permissionNodes -> {
            List<String> matchingKeys = matchingPermissionKeys(requiredPermissionKey, permissionNodes);
            List<CompletableFuture<List<PermissionRule>>> futures = matchingKeys.stream()
                    .map(permissions::listRules)
                    .toList();

            CompletableFuture<List<Rank>> ranksFuture = catalog.listActiveRanks();

            return CompletableFuture.allOf(
                            CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)),
                            ranksFuture
                    )
                    .thenApply(_ignored -> {
                        Map<String, List<PermissionRule>> rulesByKey = new java.util.HashMap<>();
                        for (int i = 0; i < matchingKeys.size(); i++) {
                            rulesByKey.put(matchingKeys.get(i), futures.get(i).join());
                        }
                        return hasAllowingPermissionRule(
                                player,
                                requiredPermissionKey,
                                permissionNodes,
                                rulesByKey,
                                ranksFuture.join()
                        );
                    });
        });
    }

    public static boolean hasMinimumRank(
            InferrisPlayer player,
            String requiredRankKey,
            List<Rank> ranks
    ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(ranks, "ranks");
        if (requiredRankKey == null || player.rankAssignments() == null) {
            return false;
        }

        Map<String, Rank> ranksByKey = ranks.stream()
                .collect(Collectors.toMap(Rank::key, Function.identity(), (left, _right) -> left));
        Rank required = ranksByKey.get(requiredRankKey);
        if (required == null || required.groupKey() == null) {
            return false;
        }

        return player.rankAssignments().stream()
                .map(assignment -> ranksByKey.get(assignment.rankKey()))
                .filter(Objects::nonNull)
                .anyMatch(rank -> required.groupKey().equals(rank.groupKey()) && rank.tier() >= required.tier());
    }

    public static boolean hasAllowingPermissionRule(
            InferrisPlayer player,
            String requiredPermissionKey,
            List<PermissionNode> permissionNodes,
            Map<String, List<PermissionRule>> rulesByPermissionKey
    ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(requiredPermissionKey, "requiredPermissionKey");
        Objects.requireNonNull(permissionNodes, "permissionNodes");
        Objects.requireNonNull(rulesByPermissionKey, "rulesByPermissionKey");
        if (player.rankAssignments() == null) {
            return false;
        }

        List<String> playerRankKeys = player.rankAssignments().stream()
                .map(PlayerRankSummary::rankKey)
                .toList();

        return matchingPermissionKeys(requiredPermissionKey, permissionNodes).stream()
                .flatMap(permissionKey -> rulesByPermissionKey.getOrDefault(permissionKey, List.of()).stream())
                .anyMatch(rule -> "allow".equals(rule.effect())
                        && (rule.rankKey() == null || playerRankKeys.contains(rule.rankKey())));
    }

    public static boolean hasAllowingPermissionRule(
            InferrisPlayer player,
            String requiredPermissionKey,
            List<PermissionNode> permissionNodes,
            Map<String, List<PermissionRule>> rulesByPermissionKey,
            List<Rank> ranks
    ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(requiredPermissionKey, "requiredPermissionKey");
        Objects.requireNonNull(permissionNodes, "permissionNodes");
        Objects.requireNonNull(rulesByPermissionKey, "rulesByPermissionKey");
        Objects.requireNonNull(ranks, "ranks");

        List<PermissionRule> matchingRules =
                matchingPermissionKeys(requiredPermissionKey, permissionNodes).stream()
                        .flatMap(permissionKey -> rulesByPermissionKey.getOrDefault(permissionKey, List.of()).stream())
                        .filter(rule -> rankRuleApplies(player, rule, ranks))
                        .toList();

        if (matchingRules.stream().anyMatch(rule -> "deny".equals(rule.effect()))) {
            return false;
        }

        return matchingRules.stream().anyMatch(rule -> "allow".equals(rule.effect()));
    }

    public static boolean rankRuleApplies(
            InferrisPlayer player,
            PermissionRule rule,
            List<Rank> ranks
    ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(ranks, "ranks");
        return rule.rankKey() == null || hasMinimumRank(player, rule.rankKey(), ranks);
    }

    public static List<String> matchingPermissionKeys(
            String requiredPermissionKey,
            List<PermissionNode> permissionNodes
    ) {
        return permissionNodes.stream()
                .map(PermissionNode::key)
                .filter(permissionKey -> permissionKey.equals(requiredPermissionKey)
                        || (permissionKey.endsWith("*")
                        && requiredPermissionKey.startsWith(permissionKey.substring(0, permissionKey.length() - 1))))
                .toList();
    }

    public record AccessDecision(boolean allowed, String reason) {
        public static AccessDecision allow() {
            return new AccessDecision(true, null);
        }

        public static AccessDecision denied(String reason) {
            return new AccessDecision(false, reason);
        }
    }
}
