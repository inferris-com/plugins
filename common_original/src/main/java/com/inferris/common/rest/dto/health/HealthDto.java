package com.inferris.common.rest.dto.health;

public final class HealthDto {
    private HealthDto() {
    }

    public record HealthResponse(boolean ok) {
    }
}
