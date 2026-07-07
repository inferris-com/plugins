package com.inferris.common.domain.chat;

import java.util.Map;
import java.util.UUID;

public record ChatMessage(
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
    public ChatMessage {
        moderationMetadata = moderationMetadata == null ? Map.of() : Map.copyOf(moderationMetadata);
    }
}
