package com.inferris.common.rest.service;

import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.permission.PermissionNode;
import com.inferris.common.domain.permission.PermissionRule;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerRankSummary;
import com.inferris.common.service.InferrisPermissionService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InferrisPermissionServiceTest {
    @Test
    void wildcardGrantAppliesConcretePermissionNode() {
        InferrisPlayer player = playerWithRank("moderator");
        PermissionNode wildcard = permission("moderation.punish.*");
        PermissionNode concrete = permission("moderation.punish.ban");

        Set<String> effectivePermissions = InferrisPermissionService.effectivePermissions(
                player,
                List.of(wildcard, concrete),
                Map.of(
                        wildcard.key(), List.of(rule(wildcard, "moderator", "allow")),
                        concrete.key(), List.of()
                ),
                List.of(rank("moderator", 2))
        );

        assertTrue(effectivePermissions.contains("moderation.punish.*"));
        assertTrue(effectivePermissions.contains("moderation.punish.ban"));
        assertTrue(InferrisPermissionService.matchesAny("moderation.punish.ban", effectivePermissions));
    }

    @Test
    void denyRuleOverridesAllowRule() {
        InferrisPlayer player = playerWithRank("moderator");
        PermissionNode permission = permission("players.badge.award");

        Set<String> effectivePermissions = InferrisPermissionService.effectivePermissions(
                player,
                List.of(permission),
                Map.of(permission.key(), List.of(
                        rule(permission, "moderator", "allow"),
                        rule(permission, "moderator", "deny")
                )),
                List.of(rank("moderator", 2))
        );

        assertFalse(effectivePermissions.contains("players.badge.award"));
    }

    private static InferrisPlayer playerWithRank(String rankKey) {
        return new InferrisPlayer(
                UUID.randomUUID(),
                "Tester",
                "0",
                "0",
                "global",
                null,
                List.of(),
                List.of(new PlayerRankSummary("staff", rankKey)),
                "0",
                "0",
                null
        );
    }

    private static PermissionNode permission(String key) {
        return new PermissionNode(
                UUID.randomUUID(),
                key,
                "test",
                null,
                true,
                "0",
                "0"
        );
    }

    private static PermissionRule rule(
            PermissionNode permission,
            String rankKey,
            String effect
    ) {
        return new PermissionRule(
                permission.id(),
                permission.key(),
                rankKey,
                effect,
                "0",
                "0"
        );
    }

    private static Rank rank(String key, int tier) {
        return new Rank(
                key,
                "staff",
                key,
                null,
                null,
                null,
                tier,
                true,
                true,
                "0",
                "0"
        );
    }
}
