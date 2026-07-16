package com.inferris.paper.config;

import com.inferris.common.redis.RedisPubSubConfig;
import com.inferris.common.rest.InferrisRestClientConfig;
import com.inferris.common.rest.generated.dto.RegisterOrUpdateServerByStableNameRequest;
import com.inferris.common.service.CacheBootstrapConfig;
import com.inferris.common.service.CacheSettings;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.concurrent.ThreadLocalRandom;
import java.util.UUID;

public record InferrisPaperConfig(
        String apiBaseUrl,
        String apiKey,
        String userAgent,
        String redisUrl,
        Path configFile,
        UUID serverId,
        String serverName,
        String serverType,
        String serverEnvironment,
        Integer serverPort,
        String serverVersion,
        boolean failOpenOnAccessError,
        boolean cacheIncludeInactive,
        List<String> cachePermissionKeys,
        Duration cacheActorTtl,
        Duration cacheCatalogTtl,
        Duration cachePlayerTtl,
        Duration cachePermissionTtl,
        Duration cacheServerTtl,
        Duration cachePunishmentTtl,
        boolean chatFailOpenOnError,
        int chatSpamWindowSeconds,
        int chatSpamMaxMessages,
        List<String> chatBlacklist,
        List<String> chatAdvertisementWhitelist,
        boolean diagnosticsRestEnabled,
        long diagnosticsRestSlowThresholdMs
) {
    public static InferrisPaperConfig load(Path dataDirectory) throws IOException {
        Files.createDirectories(dataDirectory);
        Path file = dataDirectory.resolve("inferris.properties");
        Properties properties = defaults();

        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                properties.load(reader);
            }
        } else {
            copyDefaultConfig(file);
            try (Reader reader = Files.newBufferedReader(file)) {
                properties.load(reader);
            }
        }

        String serverName = properties.getProperty("server.name");
        if (serverName == null || serverName.isBlank()) {
            serverName = generatedServerName();
            properties.setProperty("server.name", serverName);
            try (Writer writer = Files.newBufferedWriter(file)) {
                properties.store(writer, "Inferris Paper configuration");
            }
        }

        return new InferrisPaperConfig(
                properties.getProperty("api.base-url"),
                properties.getProperty("api.key"),
                properties.getProperty("api.user-agent"),
                properties.getProperty("redis.url"),
                file,
                uuidOrNull(properties.getProperty("server.id")),
                serverName,
                properties.getProperty("server.type"),
                properties.getProperty("server.environment"),
                intOrNull(properties.getProperty("server.port")),
                properties.getProperty("server.version"),
                Boolean.parseBoolean(properties.getProperty("access.fail-open-on-error")),
                Boolean.parseBoolean(properties.getProperty("cache.include-inactive")),
                csv(properties.getProperty("cache.permission-keys")),
                durationSeconds(properties, "cache.actor-ttl-seconds", CacheSettings.defaults().actorTtl()),
                durationSeconds(properties, "cache.catalog-ttl-seconds", CacheSettings.defaults().catalogTtl()),
                durationSeconds(properties, "cache.player-ttl-seconds", CacheSettings.defaults().playerTtl()),
                durationSeconds(properties, "cache.permission-ttl-seconds", CacheSettings.defaults().permissionTtl()),
                durationSeconds(properties, "cache.server-ttl-seconds", CacheSettings.defaults().serverTtl()),
                durationSeconds(properties, "cache.punishment-ttl-seconds", CacheSettings.defaults().punishmentTtl()),
                Boolean.parseBoolean(properties.getProperty("chat.fail-open-on-error")),
                intOrDefault(properties.getProperty("chat.spam-window-seconds"), 6),
                intOrDefault(properties.getProperty("chat.spam-max-messages"), 5),
                csv(properties.getProperty("chat.blacklist")),
                csv(properties.getProperty("chat.advertisement-whitelist")),
                Boolean.parseBoolean(properties.getProperty("diagnostics.rest-enabled")),
                longOrDefault(properties.getProperty("diagnostics.rest-slow-threshold-ms"), 1000)
        );
    }

    public InferrisRestClientConfig restClientConfig() {
        return new InferrisRestClientConfig(
                apiBaseUrl,
                apiKey,
                userAgent,
                Duration.ofSeconds(10),
                Duration.ofSeconds(30),
                Duration.ofSeconds(30),
                diagnosticsRestEnabled,
                diagnosticsRestSlowThresholdMs
        );
    }

    public CacheSettings cacheSettings() {
        return new CacheSettings(
                cacheActorTtl,
                cacheCatalogTtl,
                cachePlayerTtl,
                cachePermissionTtl,
                cacheServerTtl,
                cachePunishmentTtl
        );
    }

    public RedisPubSubConfig redisPubSubConfig() {
        return new RedisPubSubConfig(redisUrl);
    }

    public RegisterOrUpdateServerByStableNameRequest serverRegistrationRequest() {
        return new RegisterOrUpdateServerByStableNameRequest()
                .name(serverName)
                .type(RegisterOrUpdateServerByStableNameRequest.TypeEnum.fromValue(serverType))
                .environment(RegisterOrUpdateServerByStableNameRequest.EnvironmentEnum.fromValue(serverEnvironment))
                .status(RegisterOrUpdateServerByStableNameRequest.StatusEnum.ONLINE)
                .port(serverPort)
                .version(serverVersion);
    }

    public void persistServerId(UUID id) throws IOException {
        Properties properties = defaults();
        if (Files.exists(configFile)) {
            try (Reader reader = Files.newBufferedReader(configFile)) {
                properties.load(reader);
            }
        }
        properties.setProperty("server.id", id.toString());
        try (Writer writer = Files.newBufferedWriter(configFile)) {
            properties.store(writer, "Inferris Paper configuration");
        }
    }

    public CacheBootstrapConfig cacheBootstrapConfig() {
        return new CacheBootstrapConfig(true, true, true, cacheIncludeInactive, cachePermissionKeys);
    }

    private static void copyDefaultConfig(Path file) throws IOException {
        try (InputStream input = InferrisPaperConfig.class.getClassLoader()
                .getResourceAsStream("inferris.properties")) {
            if (input == null) {
                try (Writer writer = Files.newBufferedWriter(file)) {
                    defaults().store(writer, "Inferris Paper configuration");
                }
                return;
            }

            Files.copy(input, file);
        }
    }

    private static Properties defaults() {
        Properties properties = new Properties();
        properties.setProperty("api.base-url", InferrisRestClientConfig.DEFAULT_BASE_URL);
        properties.setProperty("api.key", "");
        properties.setProperty("api.user-agent", "Inferris-Paper");
        properties.setProperty("redis.url", RedisPubSubConfig.DEFAULT_REDIS_URL);
        properties.setProperty("server.id", "");
        properties.setProperty("server.name", "lobby");
        properties.setProperty("server.type", "paper");
        properties.setProperty("server.environment", "development");
        properties.setProperty("server.port", "25565");
        properties.setProperty("server.version", "development");
        properties.setProperty("access.fail-open-on-error", "false");
        properties.setProperty("cache.include-inactive", "false");
        properties.setProperty("cache.permission-keys", "server.access.*,server.lockdown.bypass");
        properties.setProperty("cache.actor-ttl-seconds", Long.toString(CacheSettings.defaults().actorTtl().toSeconds()));
        properties.setProperty("cache.catalog-ttl-seconds", Long.toString(CacheSettings.defaults().catalogTtl().toSeconds()));
        properties.setProperty("cache.player-ttl-seconds", Long.toString(CacheSettings.defaults().playerTtl().toSeconds()));
        properties.setProperty("cache.permission-ttl-seconds", Long.toString(CacheSettings.defaults().permissionTtl().toSeconds()));
        properties.setProperty("cache.server-ttl-seconds", Long.toString(CacheSettings.defaults().serverTtl().toSeconds()));
        properties.setProperty("cache.punishment-ttl-seconds", Long.toString(CacheSettings.defaults().punishmentTtl().toSeconds()));
        properties.setProperty("chat.fail-open-on-error", "false");
        properties.setProperty("chat.spam-window-seconds", "6");
        properties.setProperty("chat.spam-max-messages", "5");
        properties.setProperty("chat.blacklist", "");
        properties.setProperty("chat.advertisement-whitelist", "inferris.com");
        properties.setProperty("diagnostics.rest-enabled", "false");
        properties.setProperty("diagnostics.rest-slow-threshold-ms", "1000");
        return properties;
    }

    private static String generatedServerName() {
        return "paper-" + String.format(Locale.ROOT, "%08x", ThreadLocalRandom.current().nextInt());
    }

    private static Duration durationSeconds(Properties properties, String key, Duration fallback) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            return fallback;
        }

        return Duration.ofSeconds(Long.parseLong(value.trim()));
    }

    private static UUID uuidOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return UUID.fromString(value.trim());
    }

    private static Integer intOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Integer.parseInt(value.trim());
    }

    private static int intOrDefault(String value, int fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return Integer.parseInt(value.trim());
    }

    private static long longOrDefault(String value, long fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return Long.parseLong(value.trim());
    }

    private static List<String> csv(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }

        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .toList();
    }
}
