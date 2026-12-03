package com.inferris.common.service;

import com.inferris.common.domain.catalog.Group;
import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.catalog.RankTagSegment;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerRankSummary;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class EffectiveRanksTest {
    private final List<Group> groups = List.of(new Group("staff", "Staff", 100, true, "0", null),
            new Group("patron", "Patron", 10, false, "0", null));

    private Rank rank(String key, String group, int tier, boolean active, String color, String tag) {
        return new Rank(key, group, key, null, tag, color, tier, group.equals("staff"), active, "0", null,
                tag == null ? List.of() : List.of(new RankTagSegment(tag, color)));
    }

    private InferrisPlayer player(PlayerRankSummary... assignments) {
        return new InferrisPlayer(UUID.randomUUID(), "Tester", "0", "0", "global", null,
                List.of(), List.of(assignments), "0", null, null);
    }

    @Test
    void groupPriorityPrecedesRankTierAndHighestTierWinsWithinGroup() {
        var admin = rank("admin", "staff", 3, true, "#ff5555", "[Admin]");
        var mod = rank("mod", "staff", 2, true, "#38bdf8", "[Mod]");
        var donor = rank("donor", "patron", 999, true, "#f59e0b", "[Donor]");
        var result = EffectiveRanks.resolve(player(new PlayerRankSummary("patron", "donor"),
                new PlayerRankSummary("staff", "mod"), new PlayerRankSummary("staff", "admin")), groups, List.of(mod, donor, admin));
        assertEquals(List.of(admin, mod, donor), result.orderedRanks());
        assertEquals(admin, result.highestRank().orElseThrow());
        assertEquals("#ff5555", result.effectiveNameColor().orElseThrow());
        assertEquals(admin.tagSegments(), result.prefix());
    }

    @Test
    void skipsInactiveAndMismatchedRanksAndFindsHighestTaggedRank() {
        var admin = rank("admin", "staff", 3, true, "#ff5555", null);
        var inactive = rank("inactive", "staff", 99, false, "#ffffff", "[Inactive]");
        var donor = rank("donor", "patron", 1, true, "#f59e0b", "[Donor]");
        var bad = rank("bad", "patron", 100, true, "#ffffff", "[Bad]");
        var result = EffectiveRanks.resolve(player(new PlayerRankSummary("staff", "inactive"),
                new PlayerRankSummary("staff", "admin"), new PlayerRankSummary("patron", "donor"),
                new PlayerRankSummary("staff", "bad"), new PlayerRankSummary("staff", "missing")), groups, List.of(admin, inactive, donor, bad));
        assertEquals(admin, result.highestRank().orElseThrow());
        assertEquals("#ff5555", result.effectiveNameColor().orElseThrow());
        assertEquals(donor, result.prefixRank().orElseThrow());
        assertEquals(donor.tagSegments(), result.prefix());
    }

    @Test
    void noRanksMeansNoPresentationMetadata() {
        var result = EffectiveRanks.resolve(player(), groups, List.of());
        assertTrue(result.highestRank().isEmpty());
        assertTrue(result.effectiveNameColor().isEmpty());
        assertTrue(result.prefix().isEmpty());
    }
}
