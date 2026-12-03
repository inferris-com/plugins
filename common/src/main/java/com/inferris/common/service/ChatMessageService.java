package com.inferris.common.service;

import com.inferris.common.domain.chat.ChatMessage;
import com.inferris.common.rest.ApiCallExecutor;
import com.inferris.common.rest.generated.api.ChatMessagesApi;
import com.inferris.common.rest.generated.dto.ChatMessageListResponse;
import com.inferris.common.rest.generated.dto.CreateChatMessage202Response;
import com.inferris.common.rest.generated.dto.CreateChatMessageRequest;
import com.inferris.common.rest.generated.dto.CreateChatMessagesInBatch202Response;
import com.inferris.common.rest.generated.dto.CreateChatMessagesInBatchRequest;
import com.inferris.common.rest.generated.dto.ListChatMessagesIncludePendingParameter;
import com.inferris.common.rest.mapper.DomainMappers;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class ChatMessageService {
    private final ChatMessagesApi api;

    public ChatMessageService(ChatMessagesApi api) {
        this.api = Objects.requireNonNull(api, "api");
    }

    public CompletableFuture<List<ChatMessage>> listMessages(Map<String, String> query) {
        return ApiCallExecutor.list(api.listChatMessages(
                        QueryParameters.string(query, "include"),
                        QueryParameters.integer(query, "limit"),
                        QueryParameters.string(query, "cursor"),
                        QueryParameters.string(query, "beforeMs"),
                        QueryParameters.string(query, "afterMs"),
                        QueryParameters.string(query, "channelKey"),
                        QueryParameters.string(query, "originServerId"),
                        QueryParameters.string(query, "actorId"),
                        QueryParameters.string(query, "playerId"),
                        QueryParameters.string(query, "verdict"),
                        null
                ), ChatMessageListResponse::getData)
                .thenApply(rows -> rows.stream().map(DomainMappers::chatMessage).toList());
    }

    public CompletableFuture<ChatMessage> createMessage(CreateChatMessageRequest request) {
        return ApiCallExecutor.data(api.createChatMessage(request), CreateChatMessage202Response::getData)
                .thenApply(DomainMappers::chatMessage);
    }

    public CompletableFuture<List<ChatMessage>> createBatch(CreateChatMessagesInBatchRequest request) {
        return ApiCallExecutor.list(api.createChatMessagesInBatch(request), CreateChatMessagesInBatch202Response::getData)
                .thenApply(rows -> rows.stream().map(DomainMappers::chatMessage).toList());
    }

}
