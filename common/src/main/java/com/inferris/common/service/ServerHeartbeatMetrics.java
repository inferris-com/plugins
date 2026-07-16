package com.inferris.common.service;

import com.inferris.common.rest.generated.dto.RefreshServerHeartbeatAndOnlineMinecraftSessionsRequestMetrics;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

public final class ServerHeartbeatMetrics {
    private ServerHeartbeatMetrics() {
    }

    public static RefreshServerHeartbeatAndOnlineMinecraftSessionsRequestMetrics create(
            int onlinePlayerCount,
            Integer maxPlayers
    ) {
        RefreshServerHeartbeatAndOnlineMinecraftSessionsRequestMetrics metrics =
                new RefreshServerHeartbeatAndOnlineMinecraftSessionsRequestMetrics()
                        .onlinePlayerCount(nonNegative(onlinePlayerCount));
        if (maxPlayers != null) {
            metrics.maxPlayers(nonNegative(maxPlayers));
        }
        return withJvm(metrics);
    }

    public static RefreshServerHeartbeatAndOnlineMinecraftSessionsRequestMetrics withJvm(
            RefreshServerHeartbeatAndOnlineMinecraftSessionsRequestMetrics metrics
    ) {
        Runtime runtime = Runtime.getRuntime();
        Integer heapUsedBytes = integerMetric(runtime.totalMemory() - runtime.freeMemory());
        Integer heapMaxBytes = integerMetric(runtime.maxMemory());
        if (heapUsedBytes != null) {
            metrics.heapUsedBytes(heapUsedBytes);
        }
        if (heapMaxBytes != null) {
            metrics.heapMaxBytes(heapMaxBytes);
        }
        return metrics;
    }

    public static BigDecimal decimal(double value) {
        if (!Double.isFinite(value) || value < 0.0D) {
            return null;
        }
        return BigDecimal.valueOf(value);
    }

    public static Integer integerMetric(long value) {
        if (value < 0L || value > Integer.MAX_VALUE) {
            return null;
        }
        return (int) value;
    }

    public static int nonNegative(int value) {
        return Math.max(0, value);
    }

    public static Map<String, Object> extra(String platform) {
        Map<String, Object> extra = new HashMap<>();
        extra.put("platform", platform);
        return extra;
    }
}
