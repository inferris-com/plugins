package com.inferris.common.rest.client;

import com.inferris.common.rest.api.ChatMessageApi;
import com.inferris.common.rest.dto.chat.ChatMessageDto;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class ChatMessageClient {
    private final ChatMessageApi api;

    public ChatMessageClient(ChatMessageApi api) {
        this.api = Objects.requireNonNull(api, "api");
    }

    public CompletableFuture<List<ChatMessageDto.ChatMessageResponse>> listMessages(Map<String, String> query) {
        return ApiCallExecutor.list(api.listMessages(query));
    }

    public CompletableFuture<ChatMessageDto.ChatMessageResponse> createMessage(ChatMessageDto.CreateChatMessageRequest request) {
        return ApiCallExecutor.data(api.createMessage(request));
    }

    public CompletableFuture<List<ChatMessageDto.ChatMessageResponse>> createBatch(ChatMessageDto.CreateChatMessageBatchRequest request) {
        return ApiCallExecutor.list(api.createBatch(request));
    }
}
