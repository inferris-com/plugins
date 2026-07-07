package com.inferris.velocity.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

final class CommandStyle {
    static final NamedTextColor PRIMARY = NamedTextColor.AQUA;
    static final NamedTextColor MUTED = NamedTextColor.GRAY;
    static final NamedTextColor TEXT = NamedTextColor.WHITE;
    static final NamedTextColor GOOD = NamedTextColor.GREEN;
    static final NamedTextColor BAD = NamedTextColor.RED;
    static final NamedTextColor WARN = NamedTextColor.YELLOW;

    private CommandStyle() {
    }

    static Component header(String title) {
        return Component.text()
                .append(Component.text("Inferris", PRIMARY, TextDecoration.BOLD))
                .append(Component.text(" / ", MUTED))
                .append(Component.text(title, TEXT, TextDecoration.BOLD))
                .build();
    }

    static Component lines(Iterable<Component> lines) {
        TextComponent.Builder builder = Component.text();
        boolean first = true;
        for (Component line : lines) {
            if (!first) {
                builder.append(Component.newline());
            }
            builder.append(line);
            first = false;
        }
        return builder.build();
    }

    static Component line(String label, Object value) {
        return Component.text()
                .append(Component.text(label + ": ", MUTED))
                .append(Component.text(value(value), TEXT))
                .build();
    }

    static Component line(String label, Component value) {
        return Component.text()
                .append(Component.text(label + ": ", MUTED))
                .append(value)
                .build();
    }

    static Component bullet(Component content) {
        return Component.text()
                .append(Component.text(" - ", MUTED))
                .append(content)
                .build();
    }

    static Component chip(String text, NamedTextColor color) {
        return Component.text()
                .append(Component.text("[", MUTED))
                .append(Component.text(text, color))
                .append(Component.text("]", MUTED))
                .build();
    }

    static Component keyValue(String key, Object value) {
        return Component.text()
                .append(Component.text(key, PRIMARY))
                .append(Component.text("=", MUTED))
                .append(Component.text(value(value), TEXT))
                .build();
    }

    static Component join(Component separator, Iterable<Component> components) {
        TextComponent.Builder builder = Component.text();
        boolean first = true;
        for (Component component : components) {
            if (!first) {
                builder.append(separator);
            }
            builder.append(component);
            first = false;
        }
        return builder.build();
    }

    static Component error(String action, Throwable exception) {
        return Component.text()
                .append(Component.text("Failed to " + action + ": ", BAD))
                .append(Component.text(rootMessage(exception), TEXT))
                .build();
    }

    static String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage();
    }

    static String value(Object value) {
        return value == null || value.toString().isBlank() ? "-" : value.toString();
    }

    static TextColor color(String hex, NamedTextColor fallback) {
        if (hex == null || hex.isBlank()) {
            return fallback;
        }
        TextColor parsed = TextColor.fromHexString(hex.startsWith("#") ? hex : "#" + hex);
        return parsed == null ? fallback : parsed;
    }
}
