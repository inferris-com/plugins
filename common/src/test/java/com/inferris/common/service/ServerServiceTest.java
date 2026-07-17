package com.inferris.common.service;

import com.inferris.common.domain.server.InferrisServer;
import com.inferris.common.rest.api.AuthorizedPlayerSessionsApi;
import com.inferris.common.rest.generated.api.PlayerSessionsApi;
import com.inferris.common.rest.generated.api.ServersApi;
import com.inferris.common.rest.generated.dto.CreateServer200Response;
import com.inferris.common.rest.generated.dto.CreateServerLockdownRequest;
import com.inferris.common.rest.generated.dto.CreateServerRequest;
import com.inferris.common.rest.generated.dto.GetPlayerSession200Response;
import com.inferris.common.rest.generated.dto.GetServerAccessPolicy200Response;
import com.inferris.common.rest.generated.dto.GetServerLockdown200Response;
import com.inferris.common.rest.generated.dto.ListPlayerSessions200Response;
import com.inferris.common.rest.generated.dto.ListServers200Response;
import com.inferris.common.rest.generated.dto.RefreshServerHeartbeatAndOnlineMinecraftSessions200Response;
import com.inferris.common.rest.generated.dto.RefreshServerHeartbeatAndOnlineMinecraftSessionsRequest;
import com.inferris.common.rest.generated.dto.RegisterOrUpdateServerByStableNameRequest;
import com.inferris.common.rest.generated.dto.ServerHeartbeatResponse;
import com.inferris.common.rest.generated.dto.ReplaceServerAccessPolicyRequest;
import com.inferris.common.rest.generated.dto.ServerResponse;
import com.inferris.common.rest.generated.dto.StartMinecraftNetworkSession201Response;
import com.inferris.common.rest.generated.dto.StartMinecraftNetworkSessionRequest;
import com.inferris.common.rest.generated.dto.StartMinecraftServerVisit201Response;
import com.inferris.common.rest.generated.dto.StartMinecraftServerVisitRequest;
import com.inferris.common.rest.generated.dto.UpdateServerLockdownRequest;
import com.inferris.common.rest.generated.dto.UpdateServerRequest;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.ResponseBody;
import okio.Timeout;
import org.junit.jupiter.api.Test;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import java.io.IOException;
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
                new FakePlayerSessionsApi(),
                new FakeAuthorizedPlayerSessionsApi(),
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
    void heartbeatRegistersConfiguredServerWhenCachedServerIdIsMissing() {
        UUID staleServerId = UUID.randomUUID();
        UUID recreatedServerId = UUID.randomUUID();
        FakeServersApi api = new FakeServersApi(server("lobby", recreatedServerId));
        AtomicReference<InferrisServer> callbackServer = new AtomicReference<>();
        ServerService service = new ServerService(
                api,
                new FakePlayerSessionsApi(),
                new FakeAuthorizedPlayerSessionsApi(),
                CacheSettings.defaults(),
                () -> registrationRequest("lobby"),
                callbackServer::set
        );

        ServerHeartbeatResponse response = service.heartbeat(
                staleServerId,
                new RefreshServerHeartbeatAndOnlineMinecraftSessionsRequest()
                        .status(RefreshServerHeartbeatAndOnlineMinecraftSessionsRequest.StatusEnum.ONLINE)
        ).join();

        assertEquals(0, response.getMissingMojangIds().size());
        assertEquals(2, api.heartbeatCalls.get());
        assertEquals(recreatedServerId.toString(), api.lastHeartbeatServerId.get());
        assertEquals(1, api.registerCalls.get());
        assertEquals("lobby", callbackServer.get().name());

        assertEquals(recreatedServerId, service.getServerByName("lobby").join().id());
        assertEquals(0, api.getByNameCalls.get());
    }

    private static RegisterOrUpdateServerByStableNameRequest registrationRequest(String name) {
        return new RegisterOrUpdateServerByStableNameRequest()
                .name(name)
                .type(RegisterOrUpdateServerByStableNameRequest.TypeEnum.PAPER)
                .environment(RegisterOrUpdateServerByStableNameRequest.EnvironmentEnum.DEVELOPMENT)
                .status(RegisterOrUpdateServerByStableNameRequest.StatusEnum.ONLINE)
                .port(25565)
                .version("development");
    }

    private static ServerResponse server(String name, UUID id) {
        return new ServerResponse()
                .id(id)
                .name(name)
                .type("paper")
                .environment("development")
                .status("online")
                .port(25565)
                .version("development")
                .createdAtMs("0");
    }

    private static class FakeServersApi implements ServersApi {
        private final ServerResponse registeredServer;
        private final AtomicInteger getByNameCalls = new AtomicInteger();
        private final AtomicInteger registerCalls = new AtomicInteger();
        private final AtomicInteger heartbeatCalls = new AtomicInteger();
        private final AtomicReference<String> lastHeartbeatServerId = new AtomicReference<>();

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
        public Call<RefreshServerHeartbeatAndOnlineMinecraftSessions200Response> refreshServerHeartbeatAndOnlineMinecraftSessions(
                String serverId,
                RefreshServerHeartbeatAndOnlineMinecraftSessionsRequest refreshServerHeartbeatAndOnlineMinecraftSessionsRequest
        ) {
            heartbeatCalls.incrementAndGet();
            lastHeartbeatServerId.set(serverId);
            if (!registeredServer.getId().toString().equals(serverId)) {
                return new ErrorCall<>(404, "{\"error\":{\"code\":\"SERVER_NOT_FOUND\"}}");
            }
            return new CompletedCall<>(
                    new RefreshServerHeartbeatAndOnlineMinecraftSessions200Response()
                            .data(new ServerHeartbeatResponse())
            );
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

    private static class FakePlayerSessionsApi implements PlayerSessionsApi {
        @Override
        public Call<Void> endMinecraftNetworkSession(String serverId, String mojangId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<Void> endMinecraftServerVisit(String serverId, String mojangId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<GetPlayerSession200Response> getPlayerSession(UUID sessionId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<ListPlayerSessions200Response> listLivePlayerSessions(Integer limit, Integer offset, UUID playerId, UUID serverId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<ListPlayerSessions200Response> listPlayerSessions(Integer limit, Integer offset, UUID playerId, UUID serverId, String state) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<StartMinecraftNetworkSession201Response> startMinecraftNetworkSession(
                String serverId,
                StartMinecraftNetworkSessionRequest startMinecraftNetworkSessionRequest
        ) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<StartMinecraftServerVisit201Response> startMinecraftServerVisit(
                String serverId,
                StartMinecraftServerVisitRequest startMinecraftServerVisitRequest
        ) {
            throw new UnsupportedOperationException();
        }
    }

    private static class FakeAuthorizedPlayerSessionsApi implements AuthorizedPlayerSessionsApi {
        @Override
        public Call<StartMinecraftServerVisit201Response> startMinecraftServerVisit(
                String authorization,
                String serverId,
                StartMinecraftServerVisitRequest request
        ) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<Void> endMinecraftServerVisit(String authorization, String serverId, String mojangId) {
            throw new UnsupportedOperationException();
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
