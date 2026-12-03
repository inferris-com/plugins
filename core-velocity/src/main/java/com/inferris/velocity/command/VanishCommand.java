package com.inferris.velocity.command;

import com.google.inject.Inject;
import com.inferris.common.service.VanishAction;
import com.inferris.common.service.VanishService;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.slf4j.Logger;

import java.util.List;

public final class VanishCommand implements SimpleCommand {
    private final VanishService vanish;
    private final VelocityTaskExecutor executor;
    private final Logger logger;

    @Inject
    public VanishCommand(VanishService vanish, VelocityTaskExecutor executor, Logger logger) {
        this.vanish = vanish;
        this.executor = executor;
        this.logger = logger;
    }

    @Override
    public void execute(Invocation invocation) {
        if (!(invocation.source() instanceof Player player)) {
            invocation.source().sendMessage(Component.text("Only players can run this command."));
            return;
        }
        var action = VanishAction.parse(invocation.arguments());
        if (action.isEmpty()) {
            player.sendMessage(Component.text(VanishAction.USAGE));
            return;
        }
        if (action.get() == VanishAction.STATUS) {
            vanish.status(player.getUniqueId()).whenCompleteAsync((hidden, error) -> {
                if (error != null) {
                    logger.warn("Failed to read vanish state for {}.", player.getUniqueId(), error);
                    player.sendMessage(Component.text("Could not confirm vanish state. Please try again."));
                } else {
                    player.sendMessage(Component.text(hidden ? "Vanish: on" : "Vanish: off", NamedTextColor.GREEN));
                }
            }, executor);
            return;
        }
        boolean hidden = action.get() == VanishAction.ON;
        vanish.change(player.getUniqueId(), hidden).whenCompleteAsync((allowed, error) -> {
            if (error != null) {
                logger.warn("Failed to change vanish state for {}.", player.getUniqueId(), error);
                player.sendMessage(Component.text("Could not confirm vanish state. Please try again."));
            } else if (!allowed) {
                player.sendMessage(Component.text("You do not have permission to vanish."));
            } else {
                player.sendMessage(Component.text(VanishAction.stateMessage(hidden), NamedTextColor.GREEN));
            }
        }, executor);
    }

    @Override
    public List<String> suggest(Invocation invocation) {
        return invocation.source() instanceof Player ? VanishAction.suggestions(invocation.arguments()) : List.of();
    }
}
