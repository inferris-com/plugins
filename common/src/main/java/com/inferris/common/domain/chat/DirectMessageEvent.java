package com.inferris.common.domain.chat;

import java.util.UUID;

/** A routing notification, intentionally containing no private message text. */
public record DirectMessageEvent(String event, UUID messageId, UUID recipientMojangId, UUID proxyServerId) {
    public static final String CHANNEL = "direct-message.events";

    public boolean valid() {
        return "direct-message.created".equals(event) && messageId != null && recipientMojangId != null && proxyServerId != null;
    }
}
