package com.inferris.common.service;

import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerFlagDefinition;
import com.inferris.common.domain.player.PlayerRankSummary;
import com.inferris.common.service.StaffAuthorizationService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StaffAuthorizationServiceTest {
    @Test
    void requiresStaffRankAndStaffFlag() {
        InferrisPlayer player = player("1", List.of(new PlayerRankSummary("staff", "mod")));
        List<Rank> staffRanks = List.of(rank("staff", "mod"));
        List<PlayerFlagDefinition> flags = List.of(flag("STAFF", 0));

        assertTrue(StaffAuthorizationService.hasStaffRank(player, staffRanks));
        assertTrue(StaffAuthorizationService.hasStaffFlag(player, flags));
    }

    @Test
    void rejectsMissingStaffRankOrFlag() {
        List<Rank> staffRanks = List.of(rank("staff", "mod"));
        List<PlayerFlagDefinition> flags = List.of(flag("STAFF", 0));

        assertFalse(StaffAuthorizationService.hasStaffRank(player("1", List.of()), staffRanks));
        assertFalse(StaffAuthorizationService.hasStaffFlag(player("0", List.of(new PlayerRankSummary("staff", "mod"))), flags));
    }

    private static InferrisPlayer player(String bitmask, List<PlayerRankSummary> ranks) {
        return new InferrisPlayer(
                UUID.randomUUID(),
                "Player",
                bitmask,
                "0",
                "global",
                null,
                List.of(),
                ranks,
                null,
                null,
                null
        );
    }

    private static Rank rank(String groupKey, String rankKey) {
        return new Rank(
                rankKey,
                groupKey,
                "Moderator",
                null,
                null,
                null,
                1,
                true,
                true,
                null,
                null
        );
    }

    private static PlayerFlagDefinition flag(String key, int bitPosition) {
        return new PlayerFlagDefinition(key, bitPosition, "1", key, null, true, "assigned");
    }
}
