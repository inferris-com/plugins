package com.inferris.common.service;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class VanishActionTest {
    @Test
    void requiresExplicitAction() {
        assertTrue(VanishAction.parse(new String[]{}).isEmpty());
        assertEquals(VanishAction.STATUS, VanishAction.parse(new String[]{"status"}).orElseThrow());
        assertEquals(VanishAction.ON, VanishAction.parse(new String[]{"ON"}).orElseThrow());
        assertEquals(VanishAction.OFF, VanishAction.parse(new String[]{"off"}).orElseThrow());
        assertTrue(VanishAction.parse(new String[]{"toggle"}).isEmpty());
        assertTrue(VanishAction.parse(new String[]{"on", "off"}).isEmpty());
        assertEquals(List.of("on", "off"), VanishAction.suggestions(new String[]{"o"}));
        assertEquals(List.of("status"), VanishAction.suggestions(new String[]{"ST"}));
        assertEquals(List.of(), VanishAction.suggestions(new String[]{"on", ""}));
    }
}
