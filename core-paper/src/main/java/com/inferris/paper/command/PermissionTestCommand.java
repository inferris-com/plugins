package com.inferris.paper.command;

import com.google.inject.Inject;
import com.inferris.common.domain.actor.Actor;
import com.inferris.common.domain.permission.PermissionNode;
import com.inferris.common.domain.permission.PermissionRule;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerRankSummary;
import com.inferris.common.service.ActorService;
import com.inferris.common.service.PermissionService;
import com.inferris.common.service.PlayerService;
import com.inferris.paper.runtime.PaperTaskExecutor;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class PermissionTestCommand implements CommandExecutor {
    private final PlayerService players;
    private final ActorService actors;
    private final PermissionService permissions;
    private final PaperTaskExecutor executor;

    @Inject
    public PermissionTestCommand(
            PlayerService players,
            ActorService actors,
            PermissionService permissions,
            PaperTaskExecutor executor
    ) {
        this.players = players;
        this.actors = actors;
        this.permissions = permissions;
        this.executor = executor;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can run this command."));
            return true;
        }

        if (args.length != 1) {
            player.sendMessage(Component.text("Usage: /inferrisperm <permission-key>"));
            return true;
        }

        String permissionKey = args[0];
        CompletableFuture<InferrisPlayer> playerFuture = players.getPlayer(player.getUniqueId());
        CompletableFuture<Actor> actorFuture = actors.getActorByPlayer(player.getUniqueId());
        CompletableFuture<PermissionNode> permissionFuture = permissions.getPermission(permissionKey);
        CompletableFuture<List<PermissionRule>> rulesFuture = permissions.listRules(permissionKey);

        CompletableFuture.allOf(playerFuture, actorFuture, permissionFuture, rulesFuture)
                .thenAcceptAsync(_ignored -> {
                    InferrisPlayer playerProfile = playerFuture.join();
                    Actor actor = actorFuture.join();
                    PermissionNode permission = permissionFuture.join();
                    List<PermissionRule> rules = rulesFuture.join();
                    boolean allowed = isAllowed(playerProfile, rules);

                    player.sendMessage(Component.text(
                            "Inferris permission " + permission.key()
                                    + " for actor " + actor.id()
                                    + ": " + (allowed ? "allowed" : "not allowed")
                    ));
                }, executor)
                .exceptionallyAsync(exception -> {
                    player.sendMessage(Component.text("Inferris permission check failed: " + exception.getMessage()));
                    return null;
                }, executor);

        return true;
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
