package com.inferris.common.rest.domain;

import java.util.Objects;

public record ActorCredential(String token) {
    public ActorCredential {
        Objects.requireNonNull(token, "token");
        if (token.isBlank()) {
            throw new IllegalArgumentException("token must not be blank");
        }
    }

    public String authorizationHeader() {
        return "MinecraftSession " + token;
    }
}
