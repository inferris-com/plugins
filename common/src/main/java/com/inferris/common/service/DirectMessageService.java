package com.inferris.common.service;

import com.inferris.common.rest.ApiCallExecutor;
import com.inferris.common.rest.api.AuthorizedDirectMessagesApi;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.generated.dto.*;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** API-owned messaging and privacy; the client does not infer recipient availability. */
public final class DirectMessageService {
    public enum Policy { EVERYONE, FRIENDS, NOBODY }
    public enum Delivery { DELIVERED, UNCONFIRMED, BLOCKED }
    public record Sent(UUID messageId, UUID recipientPlayerId, String recipientUsername, Delivery delivery) {}
    public record Claimed(UUID messageId, UUID senderPlayerId, String senderUsername, String message) {}
    public record IgnoredPlayer(UUID playerId, String username) {}

    private final AuthorizedDirectMessagesApi api;

    public DirectMessageService(AuthorizedDirectMessagesApi api) {
        this.api = Objects.requireNonNull(api);
    }

    public CompletableFuture<Sent> send(ActorCredential credential, UUID producerId, UUID recipientId, String message) {
        var request = new SendDirectMessageRequest().producerMessageId(producerId.toString()).message(message);
        if (recipientId != null) request.recipientPlayerId(recipientId.toString());
        return ApiCallExecutor.data(api.send(credential.authorizationHeader(), request), SendDirectMessage201Response::getData)
                .thenApply(row -> new Sent(UUID.fromString(row.getMessageId()), UUID.fromString(row.getRecipientPlayerId()),
                        row.getRecipientUsername(), Delivery.valueOf(row.getDelivery().name())));
    }

    public CompletableFuture<Claimed> claim(ActorCredential credential, UUID messageId) {
        return ApiCallExecutor.data(api.claim(credential.authorizationHeader(), messageId.toString()), ClaimDirectMessage200Response::getData)
                .thenApply(row -> new Claimed(UUID.fromString(row.getMessageId()), UUID.fromString(row.getSenderPlayerId()),
                        row.getSenderUsername(), row.getMessage()));
    }

    public CompletableFuture<Void> acknowledge(ActorCredential credential, UUID messageId) {
        return ApiCallExecutor.empty(api.acknowledge(credential.authorizationHeader(), messageId.toString()));
    }

    public CompletableFuture<Policy> preferences(ActorCredential credential) {
        return ApiCallExecutor.data(api.preferences(credential.authorizationHeader()), GetDirectMessagePreferences200Response::getData)
                .thenApply(row -> Policy.valueOf(row.getPolicy().name()));
    }

    public CompletableFuture<Policy> setPreferences(ActorCredential credential, Policy policy) {
        var request = new SetDirectMessagePreferencesRequest().policy(SetDirectMessagePreferencesRequest.PolicyEnum.valueOf(policy.name()));
        return ApiCallExecutor.data(api.setPreferences(credential.authorizationHeader(), request), GetDirectMessagePreferences200Response::getData)
                .thenApply(row -> Policy.valueOf(row.getPolicy().name()));
    }

    public CompletableFuture<List<IgnoredPlayer>> ignores(ActorCredential credential, int limit, int offset) {
        return ApiCallExecutor.list(api.ignores(credential.authorizationHeader(), limit, offset), ListDirectMessageIgnores200Response::getData)
                .thenApply(rows -> rows.stream().map(row -> new IgnoredPlayer(UUID.fromString(row.getPlayerId()), row.getUsername())).toList());
    }

    public CompletableFuture<Void> setIgnore(ActorCredential credential, UUID otherId, boolean enabled) {
        return ApiCallExecutor.empty(enabled ? api.ignore(credential.authorizationHeader(), otherId.toString())
                : api.unignore(credential.authorizationHeader(), otherId.toString()));
    }
}
