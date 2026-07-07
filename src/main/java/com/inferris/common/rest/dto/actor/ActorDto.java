package com.inferris.common.rest.dto.actor;

import java.util.UUID;

public final class ActorDto {
    private ActorDto() {
    }

    public record ActorResponse(
            UUID id,
            String name,
            String type,
            String createdAtMs,
            String lastUpdatedAtMs
    ) {
    }

    public record UpdateActorRequest(
            String name,
            String type,
            String createdAtMs,
            String lastUpdatedAtMs
    ) {
    }
}
