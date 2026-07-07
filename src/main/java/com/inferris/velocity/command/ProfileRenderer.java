package com.inferris.velocity.command;

import com.inferris.common.domain.catalog.Badge;
import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerRankSummary;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

final class ProfileRenderer {
    private ProfileRenderer() {
    }

    static List<Component> publicProfileLines(InferrisPlayer player, List<Badge> badges, List<Rank> ranks) {
        List<Component> lines = new ArrayList<>();
        lines.add(CommandStyle.header("Profile " + player.username()));
        lines.add(CommandStyle.line("Player ID", player.id()));
        lines.add(CommandStyle.line("Pronouns", player.profile() == null ? null : player.profile().pronouns()));
        lines.add(CommandStyle.line("Bio", player.profile() == null ? null : player.profile().bio()));
        lines.add(CommandStyle.line("Ranks", rankSummary(player, ranks)));
        lines.add(CommandStyle.line("Badges", badgeSummary(player, badges)));
        lines.add(CommandStyle.line("Seen", player.lastSeenAtMs()));
        return lines;
    }

    static Component rankSummary(InferrisPlayer player, List<Rank> ranks) {
        Map<String, Rank> byGroupAndKey = ranks.stream()
                .collect(Collectors.toMap(rank -> rank.groupKey() + ":" + rank.key(), Function.identity(), (left, _right) -> left));
        List<Component> rendered = player.rankAssignments().stream()
                .sorted(Comparator.comparing(PlayerRankSummary::groupKey))
                .<Component>map(rank -> {
                    Rank detail = byGroupAndKey.get(rank.groupKey() + ":" + rank.rankKey());
                    String label = detail == null ? rank.rankKey() : detail.label();
                    return Component.text()
                            .append(Component.text(rank.groupKey(), NamedTextColor.GRAY))
                            .append(Component.text("=", NamedTextColor.DARK_GRAY))
                            .append(Component.text(label, CommandStyle.color(detail == null ? null : detail.usernameColorHex(), CommandStyle.PRIMARY)))
                            .build();
                })
                .toList();
        return rendered.isEmpty()
                ? Component.text("none", CommandStyle.MUTED)
                : CommandStyle.join(Component.text(", ", CommandStyle.MUTED), rendered);
    }

    static Component badgeSummary(InferrisPlayer player, List<Badge> badges) {
        Map<Integer, Badge> byId = badges.stream().collect(Collectors.toMap(Badge::id, Function.identity(), (left, _right) -> left));
        List<Component> rendered = player.badges().stream()
                .map(id -> badge(id, byId.get(id)))
                .toList();
        return rendered.isEmpty()
                ? Component.text("none", CommandStyle.MUTED)
                : CommandStyle.join(Component.text(" ", CommandStyle.MUTED), rendered);
    }

    private static Component badge(int id, Badge badge) {
        if (badge == null) {
            return Component.text("#" + id, CommandStyle.MUTED);
        }
        Component hover = Component.text()
                .append(Component.text(badge.label(), CommandStyle.color(badge.color(), CommandStyle.PRIMARY)))
                .append(Component.newline())
                .append(Component.text(CommandStyle.value(badge.description()), CommandStyle.TEXT))
                .append(Component.newline())
                .append(Component.text(badge.key(), CommandStyle.MUTED))
                .build();
        return Component.text()
                .append(Component.text(CommandStyle.value(badge.emoji()) + " ", CommandStyle.color(badge.color(), CommandStyle.PRIMARY)))
                .append(Component.text(badge.label(), CommandStyle.color(badge.color(), CommandStyle.PRIMARY)))
                .hoverEvent(HoverEvent.showText(hover))
                .build();
    }
}
