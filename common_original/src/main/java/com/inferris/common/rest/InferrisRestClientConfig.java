package com.inferris.common.rest;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;

public record InferrisRestClientConfig(
        String baseUrl,
        String apiKey,
        String userAgent,
        Duration connectTimeout,
        Duration readTimeout,
        Duration writeTimeout,
        boolean diagnosticsEnabled,
        long diagnosticsSlowThresholdMs
) {
    public static final String DEFAULT_BASE_URL = "http://127.0.0.1:3000/";
    public static final String DEFAULT_USER_AGENT = "Inferris-Minecraft";

    public InferrisRestClientConfig {
        Objects.requireNonNull(baseUrl, "baseUrl");
        Objects.requireNonNull(userAgent, "userAgent");

        Objects.requireNonNull(connectTimeout, "connectTimeout");
        Objects.requireNonNull(readTimeout, "readTimeout");
        Objects.requireNonNull(writeTimeout, "writeTimeout");

        if (baseUrl.isBlank()) {
            throw new IllegalArgumentException("baseUrl cannot be blank");
        }

        if (!baseUrl.endsWith("/")) {
            baseUrl = baseUrl + "/";
        }

        if (apiKey != null && apiKey.isBlank()) {
            apiKey = null;
        }

        if (userAgent.isBlank()) {
            throw new IllegalArgumentException("userAgent cannot be blank");
        }

        if (diagnosticsSlowThresholdMs < 0) {
            throw new IllegalArgumentException("diagnosticsSlowThresholdMs cannot be negative");
        }
    }

    public static InferrisRestClientConfig create(String baseUrl, String apiKey) {
        return new InferrisRestClientConfig(
                baseUrl,
                apiKey,
                DEFAULT_USER_AGENT,
                Duration.ofSeconds(10),
                Duration.ofSeconds(30),
                Duration.ofSeconds(30),
                false,
                1000
        );
    }

    public static InferrisRestClientConfig fromEnvironment() {
        return fromProperties(System.getProperties());
    }

    public static InferrisRestClientConfig fromProperties(Properties properties) {
        Objects.requireNonNull(properties, "properties");

        return new InferrisRestClientConfig(
                firstConfigured(properties, "INFERRIS_API_BASE_URL", "inferris.api.baseUrl")
                        .orElse(DEFAULT_BASE_URL),
                firstConfigured(
                        properties,
                        "INFERRIS_API_KEY",
                        "inferris.api.key",
                        "INFERRIS_API_TOKEN",
                        "inferris.api.token"
                ).orElse(null),
                firstConfigured(properties, "INFERRIS_API_USER_AGENT", "inferris.api.userAgent")
                        .orElse(DEFAULT_USER_AGENT),
                durationSeconds(properties, "inferris.api.connectTimeoutSeconds", "INFERRIS_API_CONNECT_TIMEOUT_SECONDS", 10),
                durationSeconds(properties, "inferris.api.readTimeoutSeconds", "INFERRIS_API_READ_TIMEOUT_SECONDS", 30),
                durationSeconds(properties, "inferris.api.writeTimeoutSeconds", "INFERRIS_API_WRITE_TIMEOUT_SECONDS", 30),
                booleanValue(properties, "inferris.api.diagnosticsEnabled", "INFERRIS_API_DIAGNOSTICS_ENABLED", false),
                longValue(properties, "inferris.api.diagnosticsSlowThresholdMs", "INFERRIS_API_DIAGNOSTICS_SLOW_THRESHOLD_MS", 1000)
        );
    }

    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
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

    private static Duration durationSeconds(
            Properties properties,
            String propertyKey,
            String envKey,
            long fallbackSeconds
    ) {
        String configured = firstConfigured(properties, envKey, propertyKey).orElse(null);
        if (configured == null) {
            return Duration.ofSeconds(fallbackSeconds);
        }

        long seconds = Long.parseLong(configured);
        if (seconds <= 0) {
            throw new IllegalArgumentException(propertyKey + " must be positive");
        }

        return Duration.ofSeconds(seconds);
    }

    private static boolean booleanValue(
            Properties properties,
            String propertyKey,
            String envKey,
            boolean fallback
    ) {
        return firstConfigured(properties, envKey, propertyKey)
                .map(Boolean::parseBoolean)
                .orElse(fallback);
    }

    private static long longValue(
            Properties properties,
            String propertyKey,
            String envKey,
            long fallback
    ) {
        String configured = firstConfigured(properties, envKey, propertyKey).orElse(null);
        if (configured == null) {
            return fallback;
        }
        return Long.parseLong(configured);
    }
}
