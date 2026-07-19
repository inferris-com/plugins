package com.inferris.common.service;

import com.inferris.common.domain.server.InferrisServer;
import com.inferris.common.rest.api.AuthorizedServerInstancesApi;
import com.inferris.common.rest.generated.api.ServerInstancesApi;
import com.inferris.common.rest.generated.api.ServersApi;
import com.inferris.common.rest.generated.dto.CreateServer200Response;
import com.inferris.common.rest.generated.dto.CreateServerLockdownRequest;
import com.inferris.common.rest.generated.dto.CreateServerRequest;
import com.inferris.common.rest.generated.dto.GetServerAccessPolicy200Response;
import com.inferris.common.rest.generated.dto.GetServerInstance200Response;
import com.inferris.common.rest.generated.dto.GetServerLockdown200Response;
import com.inferris.common.rest.generated.dto.ListServers200Response;
import com.inferris.common.rest.generated.dto.ReconcileServerInstancePresence200Response;
import com.inferris.common.rest.generated.dto.ReconcileServerInstancePresenceRequest;
import com.inferris.common.rest.generated.dto.RecordServerInstanceEvent201Response;
import com.inferris.common.rest.generated.dto.RecordServerInstanceMetrics201Response;
import com.inferris.common.rest.generated.dto.RecordServerInstanceMetricsRequest;
import com.inferris.common.rest.generated.dto.RefreshServerInstanceHeartbeat200Response;
import com.inferris.common.rest.generated.dto.RefreshServerInstanceHeartbeatRequest;
import com.inferris.common.rest.generated.dto.RegisterOrUpdateServerByStableNameRequest;
import com.inferris.common.rest.generated.dto.RegisterServerInstance201Response;
import com.inferris.common.rest.generated.dto.RegisterServerInstanceRequest;
import com.inferris.common.rest.generated.dto.RegisterServerInstanceResponse;
import com.inferris.common.rest.generated.dto.ReplaceServerAccessPolicyRequest;
import com.inferris.common.rest.generated.dto.ServerInstanceEventResponse;
import com.inferris.common.rest.generated.dto.ServerInstanceHeartbeatResponse;
import com.inferris.common.rest.generated.dto.ServerInstanceMetricsResponse;
import com.inferris.common.rest.generated.dto.ServerInstancePresenceResponse;
import com.inferris.common.rest.generated.dto.ServerResponse;
import com.inferris.common.rest.generated.dto.ServerInstanceEventRequest;
import com.inferris.common.rest.generated.dto.UpdateServerLockdownRequest;
import com.inferris.common.rest.generated.dto.UpdateServerRequest;
import com.inferris.common.rest.generated.dto.ServerStoppedEventRequest;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.ResponseBody;
import okio.Timeout;
import org.junit.jupiter.api.Test;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ServerServiceTest {
    @Test
    void getServerByNameRegistersConfiguredServerWhenApiReturnsNotFound() {
        UUID serverId = UUID.randomUUID();
        FakeServersApi api = new FakeServersApi(server("lobby", serverId));
        AtomicReference<InferrisServer> callbackServer = new AtomicReference<>();
        ServerService service = new ServerService(
                api,
                new FakeServerInstancesApi(UUID.randomUUID()),
                new FakeAuthorizedServerInstancesApi(),
                CacheSettings.defaults(),
                () -> registrationRequest("lobby"),
                callbackServer::set
        );

        InferrisServer server = service.getServerByName("lobby").join();

        assertEquals(serverId, server.id());
        assertEquals("lobby", server.name());
        assertEquals(server, callbackServer.get());
        assertEquals(1, api.getByNameCalls.get());
        assertEquals(1, api.registerCalls.get());

        assertEquals(server, service.getServerByName("lobby").join());
        assertEquals(1, api.getByNameCalls.get());
        assertEquals(1, api.registerCalls.get());
    }

    @Test
    void registersAndAuthenticatesServerInstanceCalls() {
        UUID serverId = UUID.randomUUID();
        UUID instanceId = UUID.randomUUID();
        FakeAuthorizedServerInstancesApi authorized = new FakeAuthorizedServerInstancesApi();
        ServerService service = new ServerService(
                new FakeServersApi(server("lobby", serverId)),
                new FakeServerInstancesApi(instanceId),
                authorized,
                CacheSettings.defaults()
        );

        ServerInstanceSession session = service.registerServerInstance(serverId, "boot-1", 25565, "1.21.8", 60_000).join();
        service.heartbeatServerInstance(session, new RefreshServerInstanceHeartbeatRequest()).join();
        service.recordServerInstanceMetrics(session, new RecordServerInstanceMetricsRequest().onlinePlayerCount(2)).join();
        service.reconcileServerInstancePresence(session, new ReconcileServerInstancePresenceRequest().snapshotSequence(1)).join();
        service.recordServerInstanceEvent(
                session,
                new ServerStoppedEventRequest()
                        .eventId("evt-1")
                        .sequence(1)
                        .occurredAtMs("1000")
                        .type("SERVER_STOPPED")
                        .payload(Map.of())
        ).join();

        assertEquals(instanceId, session.id());
        assertEquals("Bearer instance-token", authorized.lastAuthorization.get());
        assertEquals(instanceId.toString(), authorized.lastInstanceId.get());
        assertEquals(1, authorized.heartbeatCalls.get());
        assertEquals(1, authorized.metricsCalls.get());
        assertEquals(1, authorized.presenceCalls.get());
        assertEquals(1, authorized.eventCalls.get());
    }

    private static RegisterOrUpdateServerByStableNameRequest registrationRequest(String name) {
        return new RegisterOrUpdateServerByStableNameRequest()
                .name(name)
                .type(RegisterOrUpdateServerByStableNameRequest.TypeEnum.PAPER)
                .environment(RegisterOrUpdateServerByStableNameRequest.EnvironmentEnum.DEVELOPMENT)
                .port(25565);
    }

    private static ServerResponse server(String name, UUID id) {
        return new ServerResponse()
                .id(id)
                .name(name)
                .type("paper")
                .environment("development")
                .port(25565)
                .createdAtMs("0");
    }

    private static class FakeServersApi implements ServersApi {
        private final ServerResponse registeredServer;
        private final AtomicInteger getByNameCalls = new AtomicInteger();
        private final AtomicInteger registerCalls = new AtomicInteger();

        private FakeServersApi(ServerResponse registeredServer) {
            this.registeredServer = registeredServer;
        }

        @Override
        public Call<CreateServer200Response> getServerByStableName(String serverName) {
            getByNameCalls.incrementAndGet();
            return new ErrorCall<>(404, "{\"error\":{\"code\":\"SERVER_NOT_FOUND\"}}");
        }

        @Override
        public Call<CreateServer200Response> registerOrUpdateServerByStableName(RegisterOrUpdateServerByStableNameRequest request) {
            registerCalls.incrementAndGet();
            assertEquals(registeredServer.getName(), request.getName());
            return new CompletedCall<>(new CreateServer200Response().data(registeredServer));
        }

        @Override
        public Call<CreateServer200Response> createServer(CreateServerRequest createServerRequest) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<GetServerLockdown200Response> createServerLockdown(String serverId, CreateServerLockdownRequest createServerLockdownRequest) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<Void> deleteServer(String serverId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<Void> deleteServerAccessPolicy(String serverId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<Void> deleteServerLockdown(String serverId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<GetServerLockdown200Response> getActiveGlobalServerLockdown() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<CreateServer200Response> getServer(String serverId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<GetServerAccessPolicy200Response> getServerAccessPolicy(String serverId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<GetServerLockdown200Response> getServerLockdown(String serverId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<ListServers200Response> listServers() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<GetServerAccessPolicy200Response> replaceServerAccessPolicy(String serverId, ReplaceServerAccessPolicyRequest replaceServerAccessPolicyRequest) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<CreateServer200Response> updateServer(String serverId, UpdateServerRequest updateServerRequest) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<GetServerLockdown200Response> updateServerLockdown(String serverId, UpdateServerLockdownRequest updateServerLockdownRequest) {
            throw new UnsupportedOperationException();
        }
    }

    private static class FakeServerInstancesApi implements ServerInstancesApi {
        private final UUID instanceId;

        private FakeServerInstancesApi(UUID instanceId) {
            this.instanceId = instanceId;
        }

        @Override
        public Call<RegisterServerInstance201Response> registerServerInstance(RegisterServerInstanceRequest request) {
            assertEquals("boot-1", request.getBootId());
            return new CompletedCall<>(new RegisterServerInstance201Response().data(
                    new RegisterServerInstanceResponse()
                            .id(instanceId.toString())
                            .serverId(request.getServerId())
                            .token("instance-token")
            ));
        }

        @Override
        public Call<GetServerInstance200Response> getServerInstance(String serverInstanceId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<RefreshServerInstanceHeartbeat200Response> refreshServerInstanceHeartbeat(String serverInstanceId, RefreshServerInstanceHeartbeatRequest refreshServerInstanceHeartbeatRequest) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<RecordServerInstanceMetrics201Response> recordServerInstanceMetrics(String serverInstanceId, RecordServerInstanceMetricsRequest recordServerInstanceMetricsRequest) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<ReconcileServerInstancePresence200Response> reconcileServerInstancePresence(String serverInstanceId, ReconcileServerInstancePresenceRequest reconcileServerInstancePresenceRequest) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<RecordServerInstanceEvent201Response> recordServerInstanceEvent(String serverInstanceId, ServerInstanceEventRequest serverInstanceEventRequest) {
            throw new UnsupportedOperationException();
        }
    }

    private static class FakeAuthorizedServerInstancesApi implements AuthorizedServerInstancesApi {
        private final AtomicInteger heartbeatCalls = new AtomicInteger();
        private final AtomicInteger metricsCalls = new AtomicInteger();
        private final AtomicInteger presenceCalls = new AtomicInteger();
        private final AtomicInteger eventCalls = new AtomicInteger();
        private final AtomicReference<String> lastAuthorization = new AtomicReference<>();
        private final AtomicReference<String> lastInstanceId = new AtomicReference<>();

        @Override
        public Call<RefreshServerInstanceHeartbeat200Response> refreshServerInstanceHeartbeat(String authorization, String serverInstanceId, RefreshServerInstanceHeartbeatRequest request) {
            heartbeatCalls.incrementAndGet();
            remember(authorization, serverInstanceId);
            return new CompletedCall<>(new RefreshServerInstanceHeartbeat200Response().data(new ServerInstanceHeartbeatResponse()));
        }

        @Override
        public Call<RecordServerInstanceMetrics201Response> recordServerInstanceMetrics(String authorization, String serverInstanceId, RecordServerInstanceMetricsRequest request) {
            metricsCalls.incrementAndGet();
            remember(authorization, serverInstanceId);
            return new CompletedCall<>(new RecordServerInstanceMetrics201Response().data(new ServerInstanceMetricsResponse()));
        }

        @Override
        public Call<ReconcileServerInstancePresence200Response> reconcileServerInstancePresence(String authorization, String serverInstanceId, ReconcileServerInstancePresenceRequest request) {
            presenceCalls.incrementAndGet();
            remember(authorization, serverInstanceId);
            return new CompletedCall<>(new ReconcileServerInstancePresence200Response().data(new ServerInstancePresenceResponse()));
        }

        @Override
        public Call<RecordServerInstanceEvent201Response> recordServerInstanceEvent(String authorization, String serverInstanceId, ServerInstanceEventRequest request) {
            eventCalls.incrementAndGet();
            remember(authorization, serverInstanceId);
            return new CompletedCall<>(new RecordServerInstanceEvent201Response().data(new ServerInstanceEventResponse()));
        }

        private void remember(String authorization, String serverInstanceId) {
            lastAuthorization.set(authorization);
            lastInstanceId.set(serverInstanceId);
        }
    }

    private record CompletedCall<T>(T body) implements Call<T> {
        @Override
        public Response<T> execute() throws IOException {
            return Response.success(body);
        }

        @Override
        public void enqueue(Callback<T> callback) {
            callback.onResponse(this, Response.success(body));
        }

        @Override
        public boolean isExecuted() {
            return false;
        }

        @Override
        public void cancel() {
        }

        @Override
        public boolean isCanceled() {
            return false;
        }

        @Override
        public Call<T> clone() {
            return new CompletedCall<>(body);
        }

        @Override
        public Request request() {
            return new Request.Builder().url("http://localhost/").build();
        }

        @Override
        public Timeout timeout() {
            return Timeout.NONE;
        }
    }

    private record ErrorCall<T>(int statusCode, String body) implements Call<T> {
        @Override
        public Response<T> execute() throws IOException {
            return errorResponse();
        }

        @Override
        public void enqueue(Callback<T> callback) {
            callback.onResponse(this, errorResponse());
        }

        @Override
        public boolean isExecuted() {
            return false;
        }

        @Override
        public void cancel() {
        }

        @Override
        public boolean isCanceled() {
            return false;
        }

        @Override
        public Call<T> clone() {
            return new ErrorCall<>(statusCode, body);
        }

        @Override
        public Request request() {
            return new Request.Builder().url("http://localhost/").build();
        }

        @Override
        public Timeout timeout() {
            return Timeout.NONE;
        }

        private Response<T> errorResponse() {
            return Response.error(
                    statusCode,
                    ResponseBody.create(body, MediaType.get("application/json"))
            );
        }
    }
}
