package com.inferris.common.service;

import com.google.gson.JsonParser;
import com.inferris.common.rest.InferrisRestClient;
import com.inferris.common.rest.InferrisRestClientConfig;
import com.inferris.common.rest.domain.ActorCredential;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

class DirectMessageServiceTest {
    private record Request(String method, String path, String authorization, String body) {}

    @Test
    void forwardsActorCredentialsAndMapsEveryDirectMessageOperation() throws Exception {
        UUID id = UUID.randomUUID(), recipient = UUID.randomUUID(), sender = UUID.randomUUID(), producer = UUID.randomUUID();
        var calls = new CopyOnWriteArrayList<Request>();
        String base = "/chat-messages/direct";
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(base, exchange -> {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            calls.add(new Request(method, exchange.getRequestURI().toString(), exchange.getRequestHeaders().getFirst("Authorization"), body));
            if (path.endsWith("/ack") || (path.contains("/ignores/") && !method.equals("GET"))) {
                exchange.sendResponseHeaders(204, -1);
            } else {
                String data;
                if (path.endsWith("/claim")) {
                    data = "{\"messageId\":\"" + id + "\",\"senderPlayerId\":\"" + sender + "\",\"senderUsername\":\"Sender\",\"message\":\"private content\"}";
                } else if (path.endsWith("/preferences")) {
                    data = "{\"policy\":\"friends\"}";
                } else if (path.endsWith("/ignores")) {
                    data = "[{\"playerId\":\"" + recipient + "\",\"username\":\"Recipient\"}]";
                } else {
                    data = "{\"messageId\":\"" + id + "\",\"recipientPlayerId\":\"" + recipient + "\",\"recipientUsername\":\"Recipient\",\"delivery\":\"delivered\"}";
                }
                String response = "{\"data\":" + data + (path.endsWith("/ignores") ? ",\"meta\":{\"count\":1}" : "") + "}";
                byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(path.equals(base) ? 201 : 200, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
            exchange.close();
        });
        server.start();
        try {
            var timeout = Duration.ofSeconds(5);
            var client = InferrisRestClient.create(new InferrisRestClientConfig("http://127.0.0.1:" + server.getAddress().getPort() + "/", "server-key", "test", timeout, timeout, timeout, false, 0));
            var service = new DirectMessageService(client.authorizedDirectMessages());
            var credential = new ActorCredential("test-session");
            assertEquals(new DirectMessageService.Sent(id, recipient, "Recipient", DirectMessageService.Delivery.DELIVERED),
                    service.send(credential, producer, recipient, "hello").get(5, TimeUnit.SECONDS));
            service.send(credential, producer, null, "reply").get(5, TimeUnit.SECONDS);
            assertEquals(new DirectMessageService.Claimed(id, sender, "Sender", "private content"),
                    service.claim(credential, id).get(5, TimeUnit.SECONDS));
            service.acknowledge(credential, id).get(5, TimeUnit.SECONDS);
            assertEquals(DirectMessageService.Policy.FRIENDS, service.preferences(credential).get(5, TimeUnit.SECONDS));
            assertEquals(DirectMessageService.Policy.FRIENDS, service.setPreferences(credential, DirectMessageService.Policy.FRIENDS).get(5, TimeUnit.SECONDS));
            assertEquals(new DirectMessageService.IgnoredPlayer(recipient, "Recipient"), service.ignores(credential, 9, 8).get(5, TimeUnit.SECONDS).getFirst());
            service.setIgnore(credential, recipient, true).get(5, TimeUnit.SECONDS);
            service.setIgnore(credential, recipient, false).get(5, TimeUnit.SECONDS);
            assertEquals(9, calls.size());
            assertTrue(calls.stream().allMatch(request -> request.authorization().equals("MinecraftSession test-session")));
            var first = JsonParser.parseString(calls.get(0).body()).getAsJsonObject();
            assertEquals(producer.toString(), first.get("producerMessageId").getAsString());
            assertEquals(recipient.toString(), first.get("recipientPlayerId").getAsString());
            assertEquals("hello", first.get("message").getAsString());
            var reply = JsonParser.parseString(calls.get(1).body()).getAsJsonObject();
            assertFalse(reply.has("recipientPlayerId") && !reply.get("recipientPlayerId").isJsonNull());
            assertEquals("reply", reply.get("message").getAsString());
            assertEquals(base + "/" + id + "/claim", calls.get(2).path());
            assertEquals(base + "/" + id + "/ack", calls.get(3).path());
            assertEquals("GET", calls.get(4).method());
            assertEquals("PUT", calls.get(5).method());
            assertTrue(calls.get(6).path().contains("limit=9"));
            assertTrue(calls.get(6).path().contains("offset=8"));
            assertEquals("PUT", calls.get(7).method());
            assertEquals("DELETE", calls.get(8).method());
            assertEquals(base + "/ignores/" + recipient, calls.get(8).path());
        } finally {
            server.stop(0);
        }
    }
}
