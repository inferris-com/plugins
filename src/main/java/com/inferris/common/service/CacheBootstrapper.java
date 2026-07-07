package com.inferris.common.service;

import com.inferris.common.logging.InferrisLogger;
import com.inferris.common.domain.permission.PermissionNode;
import com.inferris.common.domain.permission.PermissionRule;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class CacheBootstrapper {
    private final InferrisServices services;
    private final CacheBootstrapConfig config;
    private final InferrisLogger logger;

    public CacheBootstrapper(InferrisServices services, CacheBootstrapConfig config) {
        this(services, config, InferrisLogger.NOOP);
    }

    public CacheBootstrapper(InferrisServices services, CacheBootstrapConfig config, InferrisLogger logger) {
        this.services = Objects.requireNonNull(services, "services");
        this.config = Objects.requireNonNull(config, "config");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public CacheWarmupReport warm() {
        return warmAsync().join();
    }

    public CompletableFuture<CacheWarmupReport> warmAsync() {
        Instant startedAt = Instant.now();
        List<CompletableFuture<CacheWarmupItem>> items = new ArrayList<>();

        if (config.catalogEnabled()) {
            warmCatalog(items);
        }

        if (config.permissionsEnabled()) {
            warmPermissions(items);
        }

        if (config.playerFlagsEnabled()) {
            warmPlayerFlags(items);
        }

        return CompletableFuture.allOf(items.toArray(CompletableFuture[]::new))
                .thenApply(_ignored -> items.stream().map(CompletableFuture::join).toList())
                .thenApply(completedItems -> {
                    CacheWarmupReport report = new CacheWarmupReport(
                            completedItems,
                            Duration.between(startedAt, Instant.now())
                    );
                    log(report);
                    return report;
                });
    }

    private void warmCatalog(List<CompletableFuture<CacheWarmupItem>> items) {
        items.add(services.catalog()
                .listGroups(false)
                .thenApply(groups -> new CacheWarmupItem("catalog.groups", groups.size(), "all")));
        items.add(services.catalog()
                .listGroups(true)
                .thenApply(groups -> new CacheWarmupItem("catalog.groups", groups.size(), "staff-only")));
        items.add(services.catalog()
                .listActiveRanks()
                .thenApply(ranks -> new CacheWarmupItem("catalog.ranks", ranks.size(), "active")));
        items.add(services.catalog()
                .listStaffRanks()
                .thenApply(ranks -> new CacheWarmupItem("catalog.ranks", ranks.size(), "staff-only")));

        if (config.includeInactive()) {
            items.add(services.catalog()
                    .listAllRanks()
                    .thenApply(ranks -> new CacheWarmupItem("catalog.ranks", ranks.size(), "all")));
        }

        items.add(services.catalog()
                .listBadges(config.includeInactive())
                .thenApply(badges -> new CacheWarmupItem(
                        "catalog.badges",
                        badges.size(),
                        config.includeInactive() ? "all" : "active"
                )));
        items.add(services.catalog()
                .listServers()
                .thenApply(servers -> new CacheWarmupItem("catalog.servers", servers.size(), "all")));
    }

    private void warmPermissions(List<CompletableFuture<CacheWarmupItem>> items) {
        CompletableFuture<List<PermissionNode>> permissionsFuture = services.permissions()
                .listPermissions(config.includeInactive(), null);

        items.add(permissionsFuture.thenApply(permissions -> new CacheWarmupItem(
                "permissions.nodes",
                permissions.size(),
                config.includeInactive() ? "all" : "active"
        )));

        items.add(permissionsFuture.thenCompose(permissions -> {
            List<String> ruleKeys = config.permissionKeys().isEmpty()
                    ? permissions.stream().map(PermissionNode::key).toList()
                    : permissions.stream()
                    .map(PermissionNode::key)
                    .filter(this::matchesConfiguredPermissionKey)
                    .toList();

            List<CompletableFuture<List<PermissionRule>>> rules = ruleKeys.stream()
                    .map(permissionKey -> services.permissions().listRules(permissionKey))
                    .toList();

            return CompletableFuture.allOf(rules.toArray(CompletableFuture[]::new))
                    .thenApply(_ignored -> {
                        int ruleCount = rules.stream()
                                .map(CompletableFuture::join)
                                .mapToInt(List::size)
                                .sum();
                        return new CacheWarmupItem(
                                "permissions.rules",
                                ruleCount,
                                config.permissionKeys().isEmpty()
                                        ? "all permissions (" + ruleKeys.size() + " keys)"
                                        : "configured patterns: " + String.join(", ", config.permissionKeys())
                                                + " (" + ruleKeys.size() + " matched keys)"
                        );
                    });
        }));
    }

    private boolean matchesConfiguredPermissionKey(String permissionKey) {
        for (String configuredKey : config.permissionKeys()) {
            if (matchesPermissionKey(permissionKey, configuredKey)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesPermissionKey(String permissionKey, String configuredKey) {
        if (configuredKey.endsWith("*")) {
            return permissionKey.startsWith(configuredKey.substring(0, configuredKey.length() - 1));
        }
        return permissionKey.equals(configuredKey);
    }

    private void warmPlayerFlags(List<CompletableFuture<CacheWarmupItem>> items) {
        items.add(services.players()
                .listFlagDefinitions(config.includeInactive())
                .thenApply(flags -> new CacheWarmupItem(
                        "players.flag-definitions",
                        flags.size(),
                        config.includeInactive() ? "all" : "active"
                )));
    }

    private void log(CacheWarmupReport report) {
        logger.info(
                "Inferris cache warmup fetched and cached {} item groups, {} total entries in {} ms.",
                report.items().size(),
                report.totalEntries(),
                report.duration().toMillis()
        );

        for (CacheWarmupItem item : report.items()) {
            logger.info("  - cached {} [{}]: {} entries", item.name(), item.detail(), item.entries());
        }
    }
}
