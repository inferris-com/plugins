package com.inferris.common.service;

import com.inferris.common.rest.InferrisRestClient;
import com.inferris.common.rest.InferrisRestClientConfig;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.generated.dto.ReplacePlayerRankAssignmentRequest;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerRankAuthorizationTest {
    @Test
    void rankMutationSendsMinecraftSessionAuthorization() throws Exception {
        UUID playerId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        AtomicReference<String> authorization = new AtomicReference<>();
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            exchange.getRequestBody().readAllBytes();
            byte[] response = ("{\"data\":{\"playerId\":\"" + playerId + "\",\"groupKey\":\"staff\",\"rankKey\":\"admin\",\"assignedAtMs\":1,\"assignedByActorId\":\"" + actorId + "\",\"source\":\"velocity-command\"}}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (var out = exchange.getResponseBody()) { out.write(response); }
        });
        server.start();
        try {
            var timeout = Duration.ofSeconds(5);
            var client = InferrisRestClient.create(new InferrisRestClientConfig(
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/", "server-key", "test",
                    timeout, timeout, timeout, false, 0));
            var players = new PlayerService(client.players(), client.authorizedPlayers(), CacheSettings.defaults());
            var result = players.replaceRank(new ActorCredential("test-session"), playerId, "staff", "admin",
                    new ReplacePlayerRankAssignmentRequest().source("velocity-command")).get(5, TimeUnit.SECONDS);
            assertEquals("MinecraftSession test-session", authorization.get());
            assertEquals("PUT", method.get());
            assertEquals("/players/" + playerId + "/ranks/staff/admin", path.get());
            assertEquals("admin", result.rankKey());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rankRemovalSendsMinecraftSessionAuthorization() throws Exception {
        UUID playerId = UUID.randomUUID();
        AtomicReference<String> authorization = new AtomicReference<>();
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
        try {
            var timeout = Duration.ofSeconds(5);
            var client = InferrisRestClient.create(new InferrisRestClientConfig(
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/", "server-key", "test",
                    timeout, timeout, timeout, false, 0));
            var players = new PlayerService(client.players(), client.authorizedPlayers(), CacheSettings.defaults());
            players.deleteRank(new ActorCredential("test-session"), playerId, "staff", "admin").get(5, TimeUnit.SECONDS);
            assertEquals("MinecraftSession test-session", authorization.get());
            assertEquals("DELETE", method.get());
            assertEquals("/players/" + playerId + "/ranks/staff/admin", path.get());
        } finally {
            server.stop(0);
        }
    }

}
