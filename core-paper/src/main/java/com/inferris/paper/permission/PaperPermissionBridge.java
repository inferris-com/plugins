package com.inferris.paper.permission;

import com.google.inject.Inject;
import com.inferris.common.service.InferrisPermissionService;
import com.inferris.paper.InferrisPaperPlugin;
import com.inferris.paper.runtime.PaperTaskExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.permissions.PermissionAttachment;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class PaperPermissionBridge implements Listener, AutoCloseable {
    private final InferrisPaperPlugin plugin;
    private final Logger logger;
    private final InferrisPermissionService permissions;
    private final PaperTaskExecutor executor;
    private final Map<UUID, PermissionAttachment> attachments = new HashMap<>();

    @Inject
    public PaperPermissionBridge(
            InferrisPaperPlugin plugin,
            Logger logger,
            InferrisPermissionService permissions,
            PaperTaskExecutor executor
    ) {
        this.plugin = plugin;
        this.logger = logger;
        this.permissions = permissions;
        this.executor = executor;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        refresh(event.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        clear(event.getPlayer());
    }

    public void refresh(Player player) {
        permissions.refresh(player.getUniqueId())
                .thenAcceptAsync(effectivePermissions -> apply(player, effectivePermissions), executor)
                .exceptionallyAsync(exception -> {
                    logger.warn(
                            "Failed to refresh Inferris permissions for {}.",
                            player.getName(),
                            exception
                    );
                    return null;
                }, executor);
    }

    private void apply(Player player, Set<String> effectivePermissions) {
        if (!player.isOnline()) {
            return;
        }

        PermissionAttachment oldAttachment = attachments.remove(player.getUniqueId());
        if (oldAttachment != null) {
            player.removeAttachment(oldAttachment);
        }

        PermissionAttachment attachment = player.addAttachment(plugin);
        effectivePermissions.forEach(permissionKey -> attachment.setPermission(permissionKey, true));
        attachments.put(player.getUniqueId(), attachment);
        player.recalculatePermissions();
        logger.debug("Applied {} Inferris permissions to {}.", effectivePermissions.size(), player.getName());
    }

    private void clear(Player player) {
        permissions.invalidate(player.getUniqueId());
        PermissionAttachment attachment = attachments.remove(player.getUniqueId());
        if (attachment != null) {
            player.removeAttachment(attachment);
            player.recalculatePermissions();
        }
    }

    @Override
    public void close() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            clear(player);
        }
    }
}
