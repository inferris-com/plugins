package com.inferris.velocity.punishment;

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
  private static final Component STAFF_PREFIX = Component.text("[STAFF] ", NamedTextColor.AQUA);

  private PunishmentMessages() {}

  public static Component banScreen(Punishment punishment) {
    return Component.text("You are banned from Inferris.\n\n")
        .append(Component.text("Reason: " + reason(punishment) + "\n"))
        .append(Component.text(expiryLine("Expires", punishment)))
        .color(TEXT_COLOR);
  }

  public static Component staffPunishmentNotice(Punishment punishment, String event) {
    String action =
        switch (punishment.type()) {
          case "ban" -> "banned";
          case "mute" -> "muted";
          case "warn" -> "warned";
          case "kick" -> "kicked";

          default -> throw new IllegalStateException("Unexpected value: " + punishment.type());
        };

    return STAFF_PREFIX.append(
        Component.text(
            "Punishment "
                + event
                + ": "
                + punishment.type()
                + " for actor "
                + punishment.subjectActorId()
                + " ("
                + reason(punishment)
                + ")"));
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
