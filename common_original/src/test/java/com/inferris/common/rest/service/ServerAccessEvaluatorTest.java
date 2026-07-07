package com.inferris.common.rest.service;

import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.permission.PermissionNode;
import com.inferris.common.domain.permission.PermissionRule;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerRankSummary;
import com.inferris.common.service.ServerAccessEvaluator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerAccessEvaluatorTest {
    private static final UUID PERMISSION_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Test
    void minimumRankAllowsSameGroupEqualOrHigherTier() {
        InferrisPlayer player = playerWithRanks(List.of(new PlayerRankSummary("staff", "admin")));
        List<Rank> ranks = List.of(
                rank("moderator", "staff", 2),
                rank("admin", "staff", 3),
                rank("supporter_ii", "patron", 3)
        );

        assertTrue(ServerAccessEvaluator.hasMinimumRank(player, "moderator", ranks));
        assertFalse(ServerAccessEvaluator.hasMinimumRank(player, "supporter_ii", ranks));
    }

    @Test
    void permissionAllowsExactRankRule() {
        InferrisPlayer player = playerWithRanks(List.of(new PlayerRankSummary("staff", "admin")));
        PermissionNode permission = permission("server.access.dev2");
        PermissionRule rule = rule("server.access.dev2", "admin", "allow");

        assertTrue(ServerAccessEvaluator.hasAllowingPermissionRule(
                player,
                "server.access.dev2",
                List.of(permission),
                Map.of("server.access.dev2", List.of(rule))
        ));
    }

    @Test
    void permissionAllowsHigherRankInSameGroup() {
        InferrisPlayer player = playerWithRanks(List.of(new PlayerRankSummary("staff", "admin")));
        PermissionNode permission = permission("moderation.punish.ban");
        PermissionRule rule = rule("moderation.punish.ban", "moderator", "allow");
        List<Rank> ranks = List.of(
                rank("moderator", "staff", 2),
                rank("admin", "staff", 3)
        );

        assertTrue(ServerAccessEvaluator.hasAllowingPermissionRule(
                player,
                "moderation.punish.ban",
                List.of(permission),
                Map.of("moderation.punish.ban", List.of(rule)),
                ranks
        ));
    }

    @Test
    void permissionAllowsWildcardRule() {
        InferrisPlayer player = playerWithRanks(List.of(new PlayerRankSummary("staff", "admin")));
        PermissionNode wildcard = permission("server.access.*");
        PermissionRule rule = rule("server.access.*", "admin", "allow");

        assertTrue(ServerAccessEvaluator.hasAllowingPermissionRule(
                player,
                "server.access.dev2",
                List.of(wildcard),
                Map.of("server.access.*", List.of(rule))
        ));
    }

    @Test
    void permissionRejectsMissingAllowRankRule() {
        InferrisPlayer player = playerWithRanks(List.of(new PlayerRankSummary("staff", "moderator")));
        PermissionNode permission = permission("server.access.dev2");
        PermissionRule rule = rule("server.access.dev2", "admin", "allow");
        List<Rank> ranks = List.of(
                rank("moderator", "staff", 2),
                rank("admin", "staff", 3)
        );

        assertFalse(ServerAccessEvaluator.hasAllowingPermissionRule(
                player,
                "server.access.dev2",
                List.of(permission),
                Map.of("server.access.dev2", List.of(rule)),
                ranks
        ));
    }

    private static InferrisPlayer playerWithRanks(List<PlayerRankSummary> ranks) {
        return new InferrisPlayer(
                UUID.fromString("00000000-0000-0000-0000-000000000100"),
                "Player",
                "0",
                "0",
                "global",
                null,
                List.of(),
                ranks,
                "0",
                null,
                null
        );
    }

    private static Rank rank(String key, String groupKey, int tier) {
        return new Rank(
                key,
                groupKey,
                key,
                null,
                null,
                null,
                tier,
                false,
                true,
                "0",
                null
        );
    }

    private static PermissionNode permission(String key) {
        return new PermissionNode(
                PERMISSION_ID,
                key,
                "development",
                null,
                true,
                "0",
                null
        );
    }

    private static PermissionRule rule(String permissionKey, String rankKey, String effect) {
        return new PermissionRule(
                PERMISSION_ID,
                permissionKey,
                rankKey,
                effect,
                "0",
                null
        );
    }
}
