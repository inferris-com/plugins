package com.inferris.common.rest.dto.chat;

import com.inferris.common.rest.domain.ActorSubject;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class ChatMessageDto {
    private ChatMessageDto() {
    }

    public record ChatMessageResponse(
            UUID id,
            String producerMessageId,
            String ingestStreamId,
            UUID actorId,
            UUID playerId,
            UUID originServerId,
            String channelKey,
            String message,
            String verdict,
            String moderationReason,
            Map<String, Object> moderationMetadata,
            boolean isFlagged,
            String occurredAtMs,
            String persistenceState
    ) {
    }

    public record CreateChatMessageRequest(
            String producerMessageId,
            UUID actorId,
            UUID playerId,
            UUID originServerId,
            String channelKey,
            String message,
            String verdict,
            String moderationReason,
            Map<String, Object> moderationMetadata,
            Boolean isFlagged,
            String occurredAtMs
    ) {
        public static CreateChatMessageRequest fromSubject(
                String producerMessageId,
                ActorSubject subject,
                UUID originServerId,
                String channelKey,
                String message,
                String verdict,
                String moderationReason,
                Map<String, Object> moderationMetadata,
                Boolean isFlagged,
                String occurredAtMs
        ) {
            Objects.requireNonNull(subject, "subject");
            return new CreateChatMessageRequest(
                    producerMessageId,
                    subject.actorId().orElse(null),
                    subject.playerId().orElse(null),
                    originServerId,
                    channelKey,
                    message,
                    verdict,
                    moderationReason,
                    moderationMetadata,
                    isFlagged,
                    occurredAtMs
            );
        }
    }

    public record CreateChatMessageBatchRequest(List<CreateChatMessageRequest> messages) {
    }
}
