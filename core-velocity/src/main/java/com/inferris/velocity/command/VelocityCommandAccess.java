package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.permission.PermissionRule;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.service.CatalogService;
import com.inferris.common.service.PermissionService;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.ServerAccessEvaluator;
import com.inferris.velocity.runtime.VelocityPlayerSessions;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class VelocityCommandAccess {
    private final PlayerService players;
    private final VelocityPlayerSessions sessions;
    private final PermissionService permissions;
    private final CatalogService catalog;

    @Inject
    public VelocityCommandAccess(
            PlayerService players,
            VelocityPlayerSessions sessions,
            PermissionService permissions,
            CatalogService catalog
    ) {
        this.players = Objects.requireNonNull(players, "players");
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    public CompletableFuture<AuthorizedPlayer> require(CommandSource source, String permissionKey) {
        if (!(source instanceof Player player)) {
            source.sendMessage(Component.text("Only players can run this command."));
            return CompletableFuture.completedFuture(null);
        }

        CompletableFuture<InferrisPlayer> profileFuture = players.getPlayerByMojangId(player.getUniqueId());

        return profileFuture
                .thenCompose(profile -> sessions.credentialOrStart(player).thenCompose(credential ->
                        hasPermission(profile, permissionKey)
                                .thenApply(allowed -> allowed ? new AuthorizedPlayer(player, profile, credential) : null)))
                .thenApply(authorized -> {
                    if (authorized == null) {
                        player.sendMessage(Component.text("You do not have permission to use this command."));
                    }
                    return authorized;
                });
    }

    private CompletableFuture<Boolean> hasPermission(
            InferrisPlayer player,
            String permissionKey
    ) {
        return permissions.listPermissions(false, null).thenCompose(permissionNodes -> {
            List<String> matchingKeys = ServerAccessEvaluator.matchingPermissionKeys(permissionKey, permissionNodes);
            List<CompletableFuture<List<PermissionRule>>> futures = matchingKeys.stream()
                    .map(permissions::listRules)
                    .toList();
            CompletableFuture<List<Rank>> ranksFuture = catalog.listActiveRanks();

            return CompletableFuture.allOf(
                            CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)),
                            ranksFuture
                    )
                    .thenApply(_ignored -> {
                        Map<String, List<PermissionRule>> rulesByKey = new HashMap<>();
                        for (int i = 0; i < matchingKeys.size(); i++) {
                            rulesByKey.put(matchingKeys.get(i), futures.get(i).join());
                        }
                        return ServerAccessEvaluator.hasAllowingPermissionRule(
                                player,
                                permissionKey,
                                permissionNodes,
                                rulesByKey,
                                ranksFuture.join()
                        );
                    });
        });
    }

    public record AuthorizedPlayer(
            Player player,
            InferrisPlayer profile,
            ActorCredential credential
    ) {
        public UUID actorId() {
            return profile.actorId();
        }
    }
}
