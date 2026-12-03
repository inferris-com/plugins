package com.inferris.common.service;

import com.inferris.common.domain.player.PlayerFlagDefinition;
import com.inferris.common.service.PlayerFlagDecoder;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerFlagDecoderTest {
    @Test
    void decodesEnabledActiveFlagKeys() {
        List<PlayerFlagDefinition> definitions = List.of(
                new PlayerFlagDefinition("STAFF", 0, "1", "Staff", null, true, "assigned"),
                new PlayerFlagDefinition("BETA", 2, "4", "Beta", null, true, "assigned"),
                new PlayerFlagDefinition("INACTIVE", 3, "8", "Inactive", null, false, "assigned")
        );

        assertEquals(Set.of("STAFF", "BETA"), PlayerFlagDecoder.enabledFlagKeys("13", definitions));
    }

    @Test
    void blankBitmaskHasNoFlags() {
        List<PlayerFlagDefinition> definitions = List.of(
                new PlayerFlagDefinition("STAFF", 0, "1", "Staff", null, true, "assigned")
        );

        assertEquals(Set.of(), PlayerFlagDecoder.enabledFlagKeys("", definitions));
    }

    @Test
    void malformedBitmaskHasNoFlags() {
        List<PlayerFlagDefinition> definitions = List.of(
                new PlayerFlagDefinition("STAFF", 0, "1", "Staff", null, true, "assigned")
        );

        assertEquals(Set.of(), PlayerFlagDecoder.enabledFlagKeys("nope", definitions));
    }
}
