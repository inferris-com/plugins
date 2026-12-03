package com.inferris.common.domain.server;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ServerAvailabilityTest {
    @Test
    void distinguishesOfflineFromStaleAndUnknown() {
        assertEquals(ServerAvailability.ONLINE, ServerAvailability.fromSnapshot("online", false));
        assertEquals(ServerAvailability.STALE, ServerAvailability.fromSnapshot("online", true));
        assertEquals(ServerAvailability.OFFLINE, ServerAvailability.fromSnapshot("offline", true));
        assertEquals(ServerAvailability.UNKNOWN, ServerAvailability.fromSnapshot("online", null));
        assertEquals(ServerAvailability.UNKNOWN, ServerAvailability.fromSnapshot(null, null));
    }
}
