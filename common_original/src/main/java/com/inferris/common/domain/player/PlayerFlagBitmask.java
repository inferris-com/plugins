package com.inferris.common.domain.player;

import java.util.List;

public record PlayerFlagBitmask(String value, String binary, List<PlayerFlagDefinition> flags, List<String> unknownBits) {
    public PlayerFlagBitmask {
        flags = flags == null ? List.of() : List.copyOf(flags);
        unknownBits = unknownBits == null ? List.of() : List.copyOf(unknownBits);
    }
}
