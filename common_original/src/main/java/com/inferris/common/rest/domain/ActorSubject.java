package com.inferris.common.rest.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public sealed interface ActorSubject permits ActorSubject.Actor, ActorSubject.Player {
    Optional<UUID> actorId();

    Optional<UUID> playerId();

    static Actor actor(UUID actorId) {
        return new Actor(actorId);
    }

    static Player player(UUID playerId) {
        return new Player(playerId);
    }

    record Actor(UUID id) implements ActorSubject {
        public Actor {
            Objects.requireNonNull(id, "id");
        }

        @Override
        public Optional<UUID> actorId() {
            return Optional.of(id);
        }

        @Override
        public Optional<UUID> playerId() {
            return Optional.empty();
        }
    }

    record Player(UUID id) implements ActorSubject {
        public Player {
            Objects.requireNonNull(id, "id");
        }

        @Override
        public Optional<UUID> actorId() {
            return Optional.empty();
        }

        @Override
        public Optional<UUID> playerId() {
            return Optional.of(id);
        }
    }
}
