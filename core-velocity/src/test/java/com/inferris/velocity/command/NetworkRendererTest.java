package com.inferris.velocity.command;

import com.inferris.common.domain.server.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class NetworkRendererTest {
    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final ServerStatus ONLINE = new ServerStatus(ServerAvailability.ONLINE, "1767225600000");
    private static final ServerStatus OFFLINE = new ServerStatus(ServerAvailability.OFFLINE, null);

    @Test
    void entryShowsCompactStatusAndOffersDetails() {
        var server = new InferrisServer(ID, "Development server #1 (min rank)", "paper", "development", null, "0", null);
        var row = ServerCommand.networkEntry(server, OFFLINE);
        assertEquals(" ● Development server #1 (min rank)", plain(row));
        assertEquals(CommandStyle.BAD, row.children().getFirst().color());
        assertEquals(ClickEvent.runCommand("/server " + ID), row.clickEvent());
        var hover = plain((Component) row.hoverEvent().value());
        assertTrue(hover.contains("Port: Not configured"));
        assertTrue(hover.contains("Status: Offline"));
    }

    @Test
    void groupsServersWithoutRepeatingMetadata() {
        var first = new InferrisServer(ID, "lobby", "paper", "development", 25565, "0", null);
        var second = new InferrisServer(UUID.randomUUID(), "velocity", "velocity", "development", 25565, "0", null);
        String text = plain(ServerCommand.renderNetwork(List.of(second, first), Map.of(ID, ONLINE, second.id(), OFFLINE)));
        assertTrue(text.contains("1 / 2 online\n\nDevelopment\n ● lobby\n ● velocity"));
        assertFalse(text.contains("25565"));
        assertFalse(text.contains("[paper]"));
        assertTrue(plain(ServerCommand.renderNetwork(List.of(first), Map.of())).contains("some unconfirmed"));
        assertFalse(plain(ServerCommand.renderNetwork(List.of(), Map.of())).contains("Click to inspect"));
    }

    @Test
    void detailsShowReadableAccessAndLockdownInformation() {
        var server = new InferrisServer(ID, "lobby", "paper", "development", 25565, "1767225600000", null);
        var policy = new ServerAccessPolicy(UUID.randomUUID(), "permission", UUID.randomUUID(), null, "Test access", "0", null);
        var lockdown = new ServerLockdown(UUID.randomUUID(), "global", null, "admin", "Maintenance", null, true, "1767225600000", null);
        var view = ServerCommand.renderServer(server, ONLINE, policy, "server.access.dev2", Optional.empty(), Optional.of(lockdown));
        String text = plain(view);
        assertTrue(text.contains("● Online"));
        assertTrue(text.contains("Permission: server.access.dev2"));
        assertTrue(text.contains("Network lockdown"));
        assertTrue(text.contains("Reason: Maintenance"));
        assertTrue(text.contains("Ends: Indefinite"));
        assertFalse(text.contains(ID.toString()));
        assertTrue(text.contains("Registered: Jan 1, 2026"));
    }

    private static String plain(Component component) {
        StringBuilder result = new StringBuilder();
        if (component instanceof TextComponent text) result.append(text.content());
        for (Component child : component.children()) result.append(plain(child));
        return result.toString();
    }
}
