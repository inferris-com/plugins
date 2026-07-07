package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.inferris.common.domain.permission.PermissionNode;
import com.inferris.common.domain.permission.PermissionRule;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerRankSummary;
import com.inferris.common.service.PermissionService;
import com.inferris.common.service.PlayerService;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class PermissionTestCommand implements SimpleCommand {
    private final PlayerService players;
    private final PermissionService permissions;
    private final VelocityTaskExecutor executor;

    @Inject
    public PermissionTestCommand(
            PlayerService players,
            PermissionService permissions,
            VelocityTaskExecutor executor
    ) {
        this.players = players;
        this.permissions = permissions;
        this.executor = executor;
    }

    @Override
    public void execute(Invocation invocation) {
        if (!(invocation.source() instanceof Player player)) {
            invocation.source().sendMessage(Component.text("Only players can run this command."));
            return;
        }

        String[] args = invocation.arguments();
        if (args.length != 1) {
            player.sendMessage(Component.text("Usage: /inferrisperm <permission-key>"));
            return;
        }

        String permissionKey = args[0];

        CompletableFuture<InferrisPlayer> playerFuture = players.getPlayerByMojangId(player.getUniqueId());
        CompletableFuture<PermissionNode> permissionFuture = permissions.getPermission(permissionKey);
        CompletableFuture<List<PermissionRule>> rulesFuture = permissions.listRules(permissionKey);

        CompletableFuture.allOf(playerFuture, permissionFuture, rulesFuture)
                .thenAcceptAsync(_ignored -> {
                    InferrisPlayer playerProfile = playerFuture.join();
                    PermissionNode permission = permissionFuture.join();
                    List<PermissionRule> rules = rulesFuture.join();
                    boolean allowed = isAllowed(playerProfile, rules);

                    player.sendMessage(Component.text(
                            "Inferris permission " + permission.key()
                                    + " for actor " + playerProfile.actorId()
                                    + ": " + (allowed ? "allowed" : "not allowed")
                    ));
                }, executor)
                .exceptionallyAsync(exception -> {
                    player.sendMessage(Component.text("Inferris permission check failed: " + exception.getMessage()));
                    return null;
                }, executor);
    }

    private boolean isAllowed(
            InferrisPlayer player,
            List<PermissionRule> rules
    ) {
        for (PermissionRule rule : rules) {
            if (!"allow".equals(rule.effect())) {
                continue;
            }

            for (PlayerRankSummary rank : player.rankAssignments()) {
                if (rank.rankKey().equals(rule.rankKey())) {
                    return true;
                }
            }
        }

        return false;
    }
}
