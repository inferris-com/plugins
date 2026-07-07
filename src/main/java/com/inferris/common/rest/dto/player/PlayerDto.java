package com.inferris.common.rest.dto.player;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.UUID;

public final class PlayerDto {
    private PlayerDto() {
    }

    public record PlayerSummaryResponse(
            UUID id,
            UUID mojangId,
            UUID actorId,
            String username,
            String flags,
            String orbs,
            String chatChannel
    ) {
    }

    public record PlayerResponse(
            UUID id,
            UUID mojangId,
            UUID actorId,
            String username,
            String flags,
            String orbs,
            String chatChannel,
            PlayerProfileEmbeddedResponse profile,
            List<Integer> badges,
            List<PlayerRankSummaryResponse> rankAssignments,
            String createdAtMs,
            String lastSeenAtMs,
            UUID lastServerId
    ) {
    }

    public record PlayerProfileEmbeddedResponse(
            String bio,
            String pronouns,
            Integer featuredBadgeId,
            String locale,
            JsonElement preferences
    ) {
    }

    public record PlayerProfileResponse(
            UUID playerId,
            String bio,
            String pronouns,
            Integer featuredBadgeId,
            String locale,
            JsonElement preferences
    ) {
    }

    public record PlayerRankSummaryResponse(String groupKey, String rankKey) {
    }

    public record PlayerRankAssignmentResponse(
            UUID playerId,
            String groupKey,
            String rankKey,
            String assignedAtMs,
            UUID assignedByActorId,
            String source
    ) {
    }

    public record PlayerBadgeAssignmentResponse(
            UUID playerId,
            int badgeId,
            String earnedAtMs,
            String source
    ) {
    }

    public record PlayerFlagDefinitionResponse(
            String key,
            int bitPosition,
            String bitValue,
            String label,
            String description,
            boolean isActive
    ) {
    }

    public record PlayerFlagBitmaskResponse(
            String value,
            String binary,
            List<PlayerFlagDefinitionResponse> flags,
            List<String> unknownBits
    ) {
    }

    public record PlayerNicknameResponse(
            String id,
            UUID playerId,
            String nickname,
            String coverRankKey,
            JsonElement meta,
            boolean isActive,
            UUID revokedByActorId,
            String createdAtMs,
            String revokedAtMs
    ){
    }

    public record CreatePlayerRequest(
            UUID id,
            UUID mojangId,
            String username,
            String flags,
            String orbs,
            String chatChannel
    ) {
    }

    public record UpdatePlayerRequest(
            String username,
            String flags,
            String orbs,
            String chatChannel
    ) {
    }

    public record UpdatePlayerProfileRequest(
            String bio,
            String pronouns,
            @SerializedName("featured_badge_id") Integer featuredBadgeId,
            String locale,
            List<String> preferences
    ) {
    }

    public record ReplaceRankAssignmentRequest(String source) {
    }

    public record CreateBadgeAssignmentRequest(int badgeId, String source) {
    }

    public record CreatePlayerNicknameRequest(
            String nickname,
            String coverRankKey,
            JsonElement meta
    ){}
}
