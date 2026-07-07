package com.inferris.common.service;

import com.inferris.common.domain.player.PlayerFlagDefinition;

import java.math.BigInteger;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class PlayerFlagDecoder {
    private PlayerFlagDecoder() {
    }

    public static Set<String> enabledFlagKeys(
            String bitmask,
            List<PlayerFlagDefinition> definitions
    ) {
        Objects.requireNonNull(definitions, "definitions");

        BigInteger value = parseBitmask(bitmask);
        return definitions.stream()
                .filter(PlayerFlagDefinition::isActive)
                .filter(definition -> definition.bitPosition() >= 0)
                .filter(definition -> value.testBit(definition.bitPosition()))
                .map(PlayerFlagDefinition::key)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static BigInteger parseBitmask(String bitmask) {
        if (bitmask == null || bitmask.isBlank()) {
            return BigInteger.ZERO;
        }

        try {
            BigInteger value = new BigInteger(bitmask.trim());
            return value.signum() < 0 ? BigInteger.ZERO : value;
        } catch (NumberFormatException exception) {
            return BigInteger.ZERO;
        }
    }
}
