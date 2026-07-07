package com.inferris.paper.punishment;

import com.inferris.common.domain.punishment.Punishment;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public final class PunishmentMessages {
    private static final DateTimeFormatter EXPIRY_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    private static final NamedTextColor TEXT_COLOR = NamedTextColor.RED;

    private PunishmentMessages() {
    }

    public static Component muteMessage(Punishment punishment) {
        return Component.text(
                        "You are muted. Reason: "
                                + reason(punishment)
                                + ". "
                                + expiryLine("Expires", punishment))
                .color(TEXT_COLOR);
    }

    private static String reason(Punishment punishment) {
        return punishment.reason() == null || punishment.reason().isBlank()
                ? "No reason provided"
                : punishment.reason();
    }

    private static String expiryLine(String label, Punishment punishment) {
        return punishment.endsAtMs() == null || punishment.endsAtMs().isBlank()
                ? "Permanent"
                : label + ": " + formatEpochMs(punishment.endsAtMs());
    }

    private static String formatEpochMs(String epochMs) {
        try {
            return EXPIRY_FORMATTER.format(Instant.ofEpochMilli(Long.parseLong(epochMs)));
        } catch (NumberFormatException exception) {
            return epochMs;
        }
    }
}
