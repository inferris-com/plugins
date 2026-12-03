package com.inferris.common.service;

import com.inferris.common.domain.server.ServerAvailability;
import com.inferris.common.domain.server.ServerStatus;
import com.inferris.common.rest.ApiCallExecutor;
import com.inferris.common.rest.InferrisRestClient;
import com.inferris.common.rest.generated.api.MetricsApi;
import com.inferris.common.rest.generated.dto.GetMetricsOverview200Response;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public final class ServerMetricsService {
    private final MetricsApi metrics;

    public ServerMetricsService(InferrisRestClient client) {
        this.metrics = client.metrics();
    }

    public CompletableFuture<Map<UUID, ServerStatus>> availability() {
        return ApiCallExecutor.data(metrics.getMetricsOverview("15m"), GetMetricsOverview200Response::getData)
                .thenApply(overview -> overview.getServers().stream().collect(Collectors.toUnmodifiableMap(
                        row -> row.getServerId(),
                        row -> new ServerStatus(ServerAvailability.fromSnapshot(row.getStatus(), row.getIsStale()), row.getLastHeartbeatAtMs()))));
    }
}
