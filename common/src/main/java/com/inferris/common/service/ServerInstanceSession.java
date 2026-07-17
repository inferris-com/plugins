package com.inferris.common.service;

import java.util.Objects;
import java.util.UUID;

public record ServerInstanceSession(UUID id, String token) {
    public ServerInstanceSession {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(token, "token");
        if (token.isBlank()) {
            throw new IllegalArgumentException("token must not be blank");
        }
    }

    public String authorizationHeader() {
        return "Bearer " + token;
    }
}
