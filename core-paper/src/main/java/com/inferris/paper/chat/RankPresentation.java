package com.inferris.paper.chat;

import com.inferris.common.service.EffectiveRanks;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

public final class RankPresentation {
    private RankPresentation() {}

    public static Component name(String username, EffectiveRanks ranks) {
        var builder = Component.text();
        var segments = ranks.prefix();
        for (var segment : segments) {
            String hex = segment.colorHex();
            TextColor color = hex == null ? null : TextColor.fromHexString(hex.startsWith("#") ? hex : "#" + hex);
            builder.append(Component.text(segment.text(), color == null ? NamedTextColor.WHITE : color));
        }
        if (!segments.isEmpty()) builder.append(Component.space());
        return builder.append(Component.text(username, NamedTextColor.WHITE)).build();
    }

    public static Component chat(Component name, Component message) {
        return name.append(Component.text(": ", NamedTextColor.WHITE)).append(message);
    }
}
