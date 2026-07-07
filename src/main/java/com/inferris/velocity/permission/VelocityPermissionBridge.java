package com.inferris.velocity.permission;

import com.google.inject.Inject;
import com.inferris.common.service.InferrisPermissionService;
import com.inferris.velocity.runtime.VelocityTaskExecutor;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.event.permission.PermissionsSetupEvent;
import com.velocitypowered.api.permission.PermissionFunction;
import com.velocitypowered.api.permission.PermissionProvider;
import com.velocitypowered.api.permission.PermissionSubject;
import com.velocitypowered.api.permission.Tristate;
import com.velocitypowered.api.proxy.Player;
import org.slf4j.Logger;

public class VelocityPermissionBridge {
    private final Logger logger;
    private final InferrisPermissionService permissions;
    private final VelocityTaskExecutor executor;

    @Inject
    public VelocityPermissionBridge(
            Logger logger,
            InferrisPermissionService permissions,
            VelocityTaskExecutor executor
    ) {
        this.logger = logger;
        this.permissions = permissions;
        this.executor = executor;
    }

    @Subscribe
    public void onPermissionsSetup(PermissionsSetupEvent event) {
        PermissionProvider previousProvider = event.getProvider();
        event.setProvider(subject -> createFunction(subject, previousProvider));
    }

    @Subscribe
    public void onPostLogin(PostLoginEvent event) {
        refresh(event.getPlayer());
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        permissions.invalidate(event.getPlayer().getUniqueId());
    }

    private PermissionFunction createFunction(PermissionSubject subject, PermissionProvider previousProvider) {
        PermissionFunction previous = previousProvider.createFunction(subject);
        if (!(subject instanceof Player player)) {
            return previous;
        }

        return permissionKey -> {
            if (permissions.hasCachedPermission(player.getUniqueId(), permissionKey)) {
                return Tristate.TRUE;
            }

            if (permissions.cachedPermissions(player.getUniqueId()).isEmpty()) {
                refresh(player);
            }

            return previous.getPermissionValue(permissionKey);
        };
    }

    private void refresh(Player player) {
        permissions.refresh(player.getUniqueId())
                .thenAcceptAsync(effectivePermissions -> logger.debug(
                        "Cached {} Inferris permissions for {}.",
                        effectivePermissions.size(),
                        player.getUsername()
                ), executor)
                .exceptionallyAsync(exception -> {
                    logger.warn(
                            "Failed to refresh Inferris permissions for {}.",
                            player.getUsername(),
                            exception
                    );
                    return null;
                }, executor);
    }
}
