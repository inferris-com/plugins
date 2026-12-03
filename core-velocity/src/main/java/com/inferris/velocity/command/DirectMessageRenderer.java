package com.inferris.velocity.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import java.util.UUID;

public final class DirectMessageRenderer {
    private static final TextColor NAME = TextColor.color(0xd8b4fe);
    private DirectMessageRenderer() {}

    public static Component message(boolean incoming, UUID playerId, String username, String message) {
        return Component.text(incoming ? "From " : "To ", NamedTextColor.GRAY)
                .append(Component.text(username, NAME)
                        .hoverEvent(Component.text("Click to compose a message", NamedTextColor.GRAY))
                        .clickEvent(ClickEvent.suggestCommand("/msg " + playerId + " ")))
                .append(Component.text(": ", NamedTextColor.GRAY))
                .append(Component.text(message, NamedTextColor.WHITE));
    }
}
