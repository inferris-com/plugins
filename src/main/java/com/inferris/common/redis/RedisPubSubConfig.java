package com.inferris.common.redis;

import java.net.URI;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;

public record RedisPubSubConfig(String redisUrl) {
    public static final String DEFAULT_REDIS_URL = "redis://localhost:6379";

    public RedisPubSubConfig {
        Objects.requireNonNull(redisUrl, "redisUrl");
        if (redisUrl.isBlank()) {
            throw new IllegalArgumentException("redisUrl cannot be blank");
        }
    }

    public URI uri() {
        return URI.create(redisUrl);
    }

    public static RedisPubSubConfig fromEnvironment() {
        return fromProperties(System.getProperties());
    }

    public static RedisPubSubConfig fromProperties(Properties properties) {
        Objects.requireNonNull(properties, "properties");
        return new RedisPubSubConfig(
                firstConfigured(properties, "INFERRIS_REDIS_URL", "REDIS_URL", "inferris.redis.url")
                        .orElse(DEFAULT_REDIS_URL)
        );
    }

    private static Optional<String> firstConfigured(Properties properties, String... keys) {
        for (String key : keys) {
            String propertyValue = properties.getProperty(key);
            if (propertyValue != null && !propertyValue.isBlank()) {
                return Optional.of(propertyValue.trim());
            }

            String envValue = System.getenv(key);
            if (envValue != null && !envValue.isBlank()) {
                return Optional.of(envValue.trim());
            }
        }

        return Optional.empty();
    }
}
