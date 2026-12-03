package com.inferris.paper.chat;

import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.catalog.RankTagSegment;
import com.inferris.common.service.EffectiveRanks;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RankPresentationTest {
    @Test
    void prefixIsLiteralAndColoredButUsernameIsWhite() {
        var rank = new Rank("admin", "staff", "Admin", null, "[Admin]", "#ff5555", 3, true, true, "0", null,
                List.of(new RankTagSegment("[", "#555555"), new RankTagSegment("Admin", "#ff5555"), new RankTagSegment("]", "#555555")));
        var name = RankPresentation.name("Tester", new EffectiveRanks(List.of(rank)));
        assertEquals("[Admin] Tester", PlainTextComponentSerializer.plainText().serialize(name));
        assertEquals(TextColor.color(0xff5555), name.children().get(1).color());
        assertEquals(NamedTextColor.WHITE, name.children().getLast().color());
        assertEquals("[Admin] Tester: Hello", PlainTextComponentSerializer.plainText().serialize(RankPresentation.chat(name, Component.text("Hello"))));
    }

    @Test
    void noPrefixProducesNoExtraSpace() {
        var name = RankPresentation.name("Tester", new EffectiveRanks(List.of()));
        assertEquals("Tester: Hello", PlainTextComponentSerializer.plainText().serialize(RankPresentation.chat(name, Component.text("Hello"))));
    }
}
