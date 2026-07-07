package com.inferris.common.service;

import com.inferris.common.domain.chat.ChatMessage;
import com.inferris.common.rest.client.ChatMessageClient;
import com.inferris.common.rest.dto.chat.ChatMessageDto;
import com.inferris.common.rest.mapper.DomainMappers;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class ChatMessageService {
    private final ChatMessageClient client;

    public ChatMessageService(ChatMessageClient client) {
        this.client = Objects.requireNonNull(client, "client");
    }

    public CompletableFuture<List<ChatMessage>> listMessages(Map<String, String> query) {
        return client.listMessages(query).thenApply(rows -> rows.stream().map(DomainMappers::chatMessage).toList());
    }

    public CompletableFuture<ChatMessage> createMessage(ChatMessageDto.CreateChatMessageRequest request) {
        return client.createMessage(request).thenApply(DomainMappers::chatMessage);
    }

    public CompletableFuture<List<ChatMessage>> createBatch(ChatMessageDto.CreateChatMessageBatchRequest request) {
        return client.createBatch(request).thenApply(rows -> rows.stream().map(DomainMappers::chatMessage).toList());
    }
}
