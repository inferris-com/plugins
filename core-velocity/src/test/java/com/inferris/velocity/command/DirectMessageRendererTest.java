package com.inferris.velocity.command;

import com.google.gson.Gson;
import com.inferris.common.domain.chat.DirectMessageEvent;
import com.inferris.common.rest.InferrisApiException;
import com.inferris.common.service.DirectMessageService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.*;

class DirectMessageRendererTest {
    @Test
    void privateMessageIsLiteralAndReplyLinkOnlyComposes() {
        UUID correspondent = UUID.randomUUID();
        var message = DirectMessageRenderer.message(true, correspondent, "Tester", "<red>hey");
        assertEquals("From Tester: <red>hey", PlainTextComponentSerializer.plainText().serialize(message));
        assertTrue(events(message).contains(ClickEvent.suggestCommand("/msg " + correspondent + " ")));
        assertEquals("To Tester: hello", PlainTextComponentSerializer.plainText().serialize(DirectMessageRenderer.message(false, correspondent, "Tester", "hello")));
    }

    @Test
    void preferencesAndIgnoresOfferExplicitControls() {
        var view = DirectMessageCommand.preferences(DirectMessageService.Policy.FRIENDS);
        assertTrue(PlainTextComponentSerializer.plainText().serialize(view).contains("● Friends only"));
        assertTrue(events(view).contains(ClickEvent.runCommand("/messages nobody")));
        var ignored = new DirectMessageService.IgnoredPlayer(UUID.randomUUID(), "Tester");
        var list = DirectMessageCommand.renderIgnores(List.of(ignored), 1);
        assertTrue(events(list).contains(ClickEvent.suggestCommand("/unignore " + ignored.playerId())));
    }

    @Test
    void errorsNeverRenderRawPrivateApiBody() {
        assertEquals("That player is unavailable for direct messages.", DirectMessageCommand.friendlyError(new InferrisApiException(404, "{\"error\":{\"code\":\"DIRECT_RECIPIENT_UNAVAILABLE\",\"message\":\"private details\"}}")));
        assertEquals("Direct messaging is temporarily unavailable.", DirectMessageCommand.friendlyError(new InferrisApiException(500, "private details")));
    }

    @Test
    void notificationContainsOnlyRoutingData() {
        UUID message = UUID.randomUUID(), recipient = UUID.randomUUID(), proxy = UUID.randomUUID();
        var gson = new Gson();
        var event = gson.fromJson("{\"event\":\"direct-message.created\",\"messageId\":\"" + message + "\",\"recipientMojangId\":\"" + recipient + "\",\"proxyServerId\":\"" + proxy + "\"}", DirectMessageEvent.class);
        assertTrue(event.valid());
        assertEquals(proxy, event.proxyServerId());
        assertFalse(new DirectMessageEvent("unknown", message, recipient, proxy).valid());
        assertFalse(gson.toJson(event).contains("\"message\":"));
    }

    private static List<ClickEvent> events(Component component) {
        return Stream.concat(Stream.ofNullable(component.clickEvent()), component.children().stream().flatMap(child -> events(child).stream())).toList();
    }
}
