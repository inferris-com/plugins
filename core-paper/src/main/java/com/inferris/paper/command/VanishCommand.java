package com.inferris.paper.command;

import com.google.inject.Inject;
import com.inferris.common.service.VanishService;
import com.inferris.paper.runtime.PaperTaskExecutor;
import com.inferris.paper.runtime.PaperVanishRuntime;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.slf4j.Logger;

public final class VanishCommand implements CommandExecutor {
    private final VanishService vanish;
    private final PaperVanishRuntime runtime;
    private final PaperTaskExecutor executor;
    private final Logger logger;

    @Inject
    public VanishCommand(VanishService vanish, PaperVanishRuntime runtime, PaperTaskExecutor executor, Logger logger) {
        this.vanish = vanish;
        this.runtime = runtime;
        this.executor = executor;
        this.logger = logger;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can run this command."));
            return true;
        }
        if (args.length != 0) return false;
        boolean hidden = command.getName().equalsIgnoreCase("vanish");
        vanish.change(player.getUniqueId(), hidden).whenCompleteAsync((allowed, error) -> {
            if (error != null) {
                logger.warn("Failed to change vanish state for {}.", player.getUniqueId(), error);
                player.sendMessage(Component.text("Could not confirm vanish state. Please try again."));
            } else if (!allowed) {
                player.sendMessage(Component.text("You do not have permission to vanish."));
            } else {
                runtime.apply();
                player.sendMessage(Component.text(hidden ? "You are vanished." : "You are visible."));
            }
        }, executor);
        return true;
    }
}
