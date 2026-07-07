package com.inferris.common.rest.service;

import com.inferris.common.domain.player.PlayerSummary;
import com.inferris.common.service.PlayerResolver;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PlayerResolverTest {
    @Test
    void exactUsernameMatchWinsOverEarlierPartialMatch() {
        UUID adminDummy = UUID.fromString("00000000-0000-0000-0000-000000000005");
        UUID dummy = UUID.fromString("00000000-0000-0000-0000-000000000003");

        PlayerSummary selected = PlayerResolver.selectMatch("Dummy", List.of(
                player(adminDummy, "AdminDummy"),
                player(dummy, "Dummy")
        ));

        assertEquals(dummy, selected.id());
    }

    @Test
    void ambiguousPartialMatchesFailClosed() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                PlayerResolver.selectMatch("Dummy", List.of(
                        player(UUID.randomUUID(), "AdminDummy"),
                        player(UUID.randomUUID(), "ModDummy")
                ))
        );

        assertEquals("Ambiguous player 'Dummy'. Matches: AdminDummy, ModDummy.", exception.getMessage());
    }

    private static PlayerSummary player(UUID id, String username) {
        return new PlayerSummary(id, username, "0", "0", "global");
    }
}
