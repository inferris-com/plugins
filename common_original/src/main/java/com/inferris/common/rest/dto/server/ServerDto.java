package com.inferris.common.rest.dto.server;

import java.util.UUID;
import java.util.List;

public final class ServerDto {
    private ServerDto() {
    }

    public record ServerResponse(
            UUID id,
            String name,
            String type,
            String environment,
            String status,
            Integer port,
            String version,
            String lastStartedAtMs,
            String lastHeartbeatAtMs,
            String createdAtMs,
            String lastUpdatedAtMs
    ) {
    }

    public record AccessResponse(
            UUID id,
            String mode,
            UUID requiredPermissionId,
            String requiredRankKey,
            String note,
            String createdAtMs,
            String updatedAtMs
    ) {
    }

    public record LockdownResponse(
            UUID id,
            String scope,
            UUID serverId,
            String requiredRankKey,
            String reason,
            UUID issuedByActorId,
            boolean isActive,
            String startedAtMs,
            String endsAtMs
    ) {
    }

    public record CreateServerRequest(
            String name,
            String type,
            String environment,
            String status,
            Integer port,
            String version
    ) {
    }

    public record UpdateServerRequest(
            String name,
            String type,
            String environment,
            String status,
            Integer port,
            String version,
            String lastStartedAtMs,
            String lastHeartbeatAtMs,
            String createdAtMs,
            String lastUpdatedAtMs
    ) {
    }

    public record ReplaceAccessRequest(
            String mode,
            UUID requiredPermissionId,
            String requiredRankKey,
            String note
    ) {
    }

    public record CreateLockdownRequest(
            String scope,
            String requiredRankKey,
            String reason,
            Boolean isActive,
            String startsAtMs,
            String endsAtMs
    ) {
    }

    public record UpdateLockdownRequest(
            String scope,
            String requiredRankKey,
            String reason,
            Boolean isActive,
            String startsAtMs,
            String endsAtMs
    ) {
    }

    public record CreatePlayerSessionRequest(
            UUID mojangId,
            String username
    ) {
    }

    public record PlayerSessionResponse(
            UUID playerId,
            UUID mojangId,
            UUID actorId,
            UUID serverId,
            UUID sessionEventId,
            String token,
            String expiresAtMs
    ) {
    }

    public record ServerHeartbeatRequest(
            String status,
            Integer port,
            String version,
            List<UUID> onlineMojangIds
    ) {
    }

    public record ServerHeartbeatResponse(
            List<UUID> refreshedMojangIds,
            List<UUID> missingMojangIds
    ) {
    }
}
