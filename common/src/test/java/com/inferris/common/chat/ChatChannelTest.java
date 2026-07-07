package com.inferris.common.chat;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChatChannelTest {
    @Test
    void parsesValidChannelsCaseInsensitively() {
        assertEquals(Optional.of(ChatChannel.GLOBAL), ChatChannel.parse("global"));
        assertEquals(Optional.of(ChatChannel.STAFF), ChatChannel.parse("STAFF"));
    }

    @Test
    void rejectsInvalidChannelsAndDefaultsStoredValueToGlobal() {
        assertEquals(Optional.empty(), ChatChannel.parse("party"));
        assertEquals(ChatChannel.GLOBAL, ChatChannel.fromStored("party"));
        assertEquals(ChatChannel.GLOBAL, ChatChannel.fromStored(null));
    }
}
