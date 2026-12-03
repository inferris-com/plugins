package com.inferris.common.rest.mapper;

import com.google.gson.Gson;
import com.inferris.common.rest.generated.dto.RankManagementResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RankVisualMappingTest {
    private final Gson gson = new Gson();

    private RankManagementResponse response(String visuals) {
        return gson.fromJson("{\"key\":\"admin\",\"groupKey\":\"staff\",\"label\":\"Admin\",\"tier\":3,\"isStaff\":true,\"isActive\":true,\"visuals\":" + visuals + "}", RankManagementResponse.class);
    }

    @Test
    void mapsConfiguredUsernameColorFromApiVisuals() {
        assertEquals("#ff5555", DomainMappers.rank(response("{\"version\":1,\"username\":{\"color\":\"#ff5555\"}}")).usernameColorHex());
    }

    @Test
    void handlesMissingAndMalformedVisuals() {
        for (String visuals : new String[]{"null", "{}", "{\"username\":null}", "{\"username\":{\"color\":42}}"}) {
            assertNull(DomainMappers.rank(response(visuals)).usernameColorHex());
        }
    }

    @Test
    void preservesLiteralMulticoloredTagSegments() {
        var rank = DomainMappers.rank(response("{\"tag\":{\"segments\":[{\"text\":\"[\",\"color\":\"#555555\"},{\"text\":\"Admin\",\"color\":\"#ff5555\"},{\"text\":\"]\",\"color\":\"#555555\"}]}}"));
        assertEquals("[Admin]", rank.displayTag());
        assertEquals(java.util.List.of(new com.inferris.common.domain.catalog.RankTagSegment("[", "#555555"),
                new com.inferris.common.domain.catalog.RankTagSegment("Admin", "#ff5555"),
                new com.inferris.common.domain.catalog.RankTagSegment("]", "#555555")), rank.tagSegments());
    }

}
