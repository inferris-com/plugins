package com.inferris.velocity.command;

import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerRankSummary;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextColor;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ProfileRendererTest {
    @Test
    void rankSummaryUsesOnlyLabelsAndConfiguredColorsWithTooltips() {
        var player = new InferrisPlayer(UUID.randomUUID(), "Tester", "0", "0", "global", null,
                List.of(), List.of(new PlayerRankSummary("staff", "admin"), new PlayerRankSummary("donor", "supporter")),
                "0", null, null);
        var admin = new Rank("admin", "staff", "Administrator", "Manages the network.", null, "#ff5555", 3, true, true, "0", null);
        var supporter = new Rank("supporter", "donor", "Supporter", null, null, "55ff55", 1, false, true, "0", null);
        var summary = ProfileRenderer.rankSummary(player, List.of(admin, supporter));
        assertEquals("Supporter, Administrator", plain(summary));
        var rendered = summary.children();
        assertEquals(TextColor.color(0x55ff55), rendered.get(0).color());
        assertEquals(TextColor.color(0xff5555), rendered.get(2).color());
        assertNotNull(rendered.get(0).hoverEvent());
        var hover = rendered.get(2).hoverEvent();
        assertNotNull(hover);
        assertEquals(HoverEvent.Action.SHOW_TEXT, hover.action());
        assertEquals("Administrator\nManages the network.", plain((Component) hover.value()));
    }

    @Test
    void datesCopyPreciseUtcTimestampsAndHandleMissingValues() {
        var date = ProfileRenderer.date("1767225600123", "Last recorded activity", "Never");
        assertEquals("Jan 1, 2026 00:00 UTC", plain(date));
        assertEquals(ClickEvent.copyToClipboard("2026-01-01T00:00:00.123Z"), date.clickEvent());
        assertNotNull(date.hoverEvent());
        var missing = ProfileRenderer.date(null, "Last recorded activity", "Never");
        assertEquals("Never", plain(missing));
        assertNull(missing.clickEvent());
        assertEquals("Unknown", plain(ProfileRenderer.date("invalid", "Registration", "Unknown")));
    }

    @Test
    void publicProfileUsesMojangUuidAndRegistrationTimestamp() {
        UUID id = UUID.randomUUID();
        UUID mojangId = UUID.fromString("12345678-1234-1234-1234-123456789abc");
        var player = new InferrisPlayer(id, mojangId, UUID.randomUUID(), "Tester", "0", "0", "global", null,
                List.of(), List.of(), "1767225600000", null, null);
        var lines = ProfileRenderer.publicProfileLines(player, List.of(), List.of());
        assertEquals("Minecraft UUID: 12345678\u20269abc", plain(lines.get(1)));
        var uuid = lines.get(1).children().get(1);
        assertEquals(ClickEvent.copyToClipboard(mojangId.toString()), uuid.clickEvent());
        assertTrue(plain((Component) uuid.hoverEvent().value()).contains(mojangId.toString()));
        assertFalse(lines.stream().map(ProfileRendererTest::plain).anyMatch(line -> line.contains(id.toString())));
        var registration = lines.stream().filter(line -> plain(line).startsWith("Registered:")).findFirst().orElseThrow();
        assertEquals("Registered: Jan 1, 2026 00:00 UTC", plain(registration));
        assertEquals(ClickEvent.copyToClipboard("2026-01-01T00:00:00Z"), registration.children().get(1).clickEvent());
        assertNull(ProfileRenderer.identifier(null, "Mojang UUID").clickEvent());
    }

    private static String plain(Component component) {
        StringBuilder text = new StringBuilder();
        if (component instanceof TextComponent value) text.append(value.content());
        for (Component child : component.children()) text.append(plain(child));
        return text.toString();
    }
}
