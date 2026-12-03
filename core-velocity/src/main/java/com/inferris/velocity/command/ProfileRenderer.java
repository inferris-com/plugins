package com.inferris.velocity.command;

import com.inferris.common.domain.catalog.Badge;
import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerRankSummary;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.TextDecoration;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

final class ProfileRenderer {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, yyyy HH:mm 'UTC'", Locale.ENGLISH).withZone(ZoneOffset.UTC);

    private ProfileRenderer() {
    }

    static List<Component> publicProfileLines(InferrisPlayer player, List<Badge> badges, List<Rank> ranks) {
        List<Component> lines = new ArrayList<>();
        lines.add(CommandStyle.header("Profile " + player.username()));
        lines.add(CommandStyle.line("Minecraft UUID", identifier(player.mojangId(), "Mojang account UUID")));
        if (player.profile() != null) {
            if (hasText(player.profile().pronouns())) lines.add(CommandStyle.line("Pronouns", player.profile().pronouns()));
            if (hasText(player.profile().bio())) lines.add(CommandStyle.line("Bio", player.profile().bio()));
        }
        lines.add(CommandStyle.line("Ranks", rankSummary(player, ranks)));
        lines.add(CommandStyle.line("Badges", badgeSummary(player, badges)));
        lines.add(CommandStyle.line("Registered", date(player.createdAtMs(), "Inferris registration", "Unknown")));
        lines.add(CommandStyle.line("Seen", date(player.lastSeenAtMs(), "Last recorded activity", "Never")));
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
                    var color = CommandStyle.color(detail == null ? null : detail.usernameColorHex(), CommandStyle.TEXT);
                    var hover = Component.text().append(Component.text(label, color, TextDecoration.BOLD));
                    if (detail != null && hasText(detail.description())) {
                        hover.append(Component.newline()).append(Component.text(detail.description(), CommandStyle.TEXT));
                    }
                    return Component.text(label, color).hoverEvent(HoverEvent.showText(hover.build()));
                })
                .toList();
        return rendered.isEmpty()
                ? Component.text("none", CommandStyle.MUTED)
                : CommandStyle.join(Component.text(", ", CommandStyle.MUTED), rendered);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    static Component identifier(UUID id, String description) {
        if (id == null) return Component.text("Unknown", CommandStyle.MUTED);
        String full = id.toString();
        String compact = full.substring(0, 8) + "\u2026" + full.substring(full.length() - 4);
        return copyable(compact, full, description, full);
    }

    static Component date(String epochMs, String description, String missing) {
        if (!hasText(epochMs)) return Component.text(missing, CommandStyle.MUTED);
        try {
            Instant instant = Instant.ofEpochMilli(Long.parseLong(epochMs));
            return copyable(DATE_FORMAT.format(instant), instant.toString(), description, instant.toString());
        } catch (NumberFormatException exception) {
            return Component.text("Unknown", CommandStyle.MUTED);
        }
    }

    private static Component copyable(String display, String clipboard, String description, String detail) {
        Component hover = Component.text()
                .append(Component.text(description, CommandStyle.PRIMARY, TextDecoration.BOLD))
                .append(Component.newline())
                .append(Component.text(detail, CommandStyle.TEXT))
                .append(Component.newline())
                .append(Component.text("Click to copy", CommandStyle.MUTED))
                .build();
        return Component.text(display, CommandStyle.TEXT)
                .hoverEvent(HoverEvent.showText(hover))
                .clickEvent(ClickEvent.copyToClipboard(clipboard));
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
