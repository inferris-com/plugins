package com.inferris.common.chat;

import java.util.Locale;
import java.util.Optional;

public enum ChatChannel {
    GLOBAL("global"),
    STAFF("staff");

    private final String key;

    ChatChannel(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public static ChatChannel fromStored(String value) {
        return parse(value).orElse(GLOBAL);
    }

    public static Optional<ChatChannel> parse(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }

        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (ChatChannel channel : values()) {
            if (channel.key.equals(normalized)) {
                return Optional.of(channel);
            }
        }
        return Optional.empty();
    }
}
