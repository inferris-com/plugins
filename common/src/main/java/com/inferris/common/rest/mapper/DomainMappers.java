package com.inferris.common.rest.mapper;

import com.inferris.common.domain.actor.Actor;
import com.inferris.common.domain.catalog.Badge;
import com.inferris.common.domain.catalog.Group;
import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.catalog.RankTagSegment;
import com.inferris.common.domain.chat.ChatMessage;
import com.inferris.common.domain.permission.PermissionNode;
import com.inferris.common.domain.permission.PermissionRule;
import com.inferris.common.domain.player.EmbeddedPlayerProfile;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.player.PlayerBadgeAssignment;
import com.inferris.common.domain.player.PlayerFlagBitmask;
import com.inferris.common.domain.player.PlayerFlagDefinition;
import com.inferris.common.domain.player.PlayerProfile;
import com.inferris.common.domain.player.PlayerRankAssignment;
import com.inferris.common.domain.player.PlayerRankSummary;
import com.inferris.common.domain.player.PlayerSummary;
import com.inferris.common.domain.punishment.Punishment;
import com.inferris.common.domain.report.Report;
import com.inferris.common.domain.report.ReportComment;
import com.inferris.common.domain.server.InferrisServer;
import com.inferris.common.domain.server.ServerAccessPolicy;
import com.inferris.common.domain.server.ServerLockdown;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import com.inferris.common.rest.generated.dto.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class DomainMappers {
    private static final Gson GSON = new Gson();

    private static UUID uuidOrNull(String value) {
        return value == null ? null : UUID.fromString(value);
    }

    private DomainMappers() {
    }

    public static Actor actor(ActorResponse dto) {
        return new Actor(dto.getId(), dto.getName(), dto.getType().getValue(), null, dto.getCreatedAtMs(), dto.getLastUpdatedAtMs());
    }

    public static Group group(GroupManagementResponse dto) {
        return new Group(dto.getKey(), dto.getLabel(), dto.getPriority(), dto.getIsStaff(), dto.getCreatedAtMs(), dto.getUpdatedAtMs());
    }

    public static Rank rank(RankManagementResponse dto) {
        List<RankTagSegment> segments = rankTagSegments(dto.getVisuals());
        return new Rank(
                dto.getKey(),
                dto.getGroupKey(),
                dto.getLabel(),
                dto.getDescription(),
                segments.isEmpty() ? null : segments.stream().map(RankTagSegment::text).collect(java.util.stream.Collectors.joining()),
                rankUsernameColor(dto.getVisuals()),
                dto.getTier(),
                dto.getIsStaff(),
                dto.getIsActive(),
                dto.getCreatedAtMs(),
                dto.getUpdatedAtMs(),
                segments
        );
    }

    private static List<RankTagSegment> rankTagSegments(Object visuals) {
        if (!(visuals instanceof Map<?, ?> metadata)
                || !(metadata.get("tag") instanceof Map<?, ?> tag)
                || !(tag.get("segments") instanceof List<?> segments)) return List.of();
        return segments.stream()
                .filter(segment -> segment instanceof Map<?, ?> map && map.get("text") instanceof String)
                .map(segment -> (Map<?, ?>) segment)
                .map(segment -> new RankTagSegment((String) segment.get("text"),
                        segment.get("color") instanceof String color ? color : null))
                .toList();
    }

    private static String rankUsernameColor(Object visuals) {
        if (visuals instanceof Map<?, ?> metadata
                && metadata.get("username") instanceof Map<?, ?> username
                && username.get("color") instanceof String color) {
            return color;
        }
        return null;
    }

    public static Badge badge(BadgeManagementResponse dto) {
        return new Badge(
                dto.getId(),
                dto.getKey(),
                dto.getLabel(),
                dto.getDescription(),
                dto.getColor(),
                dto.getEmoji(),
                dto.getDisplayOrder(),
                dto.getIsActive()
        );
    }

    public static PermissionNode permissionNode(PermissionNodeResponse dto) {
        return new PermissionNode(
                dto.getId(),
                dto.getKey(),
                dto.getCategory(),
                dto.getDescription(),
                dto.getIsActive(),
                dto.getCreatedAtMs(),
                dto.getUpdatedAtMs()
        );
    }

    public static PermissionRule permissionRule(PermissionRuleResponse dto) {
        return new PermissionRule(
                dto.getPermissionId(),
                dto.getPermissionKey(),
                dto.getRankKey(),
                dto.getEffect().getValue(),
                dto.getCreatedAtMs(),
                dto.getUpdatedAtMs()
        );
    }

    public static PlayerSummary playerSummary(PlayerSummaryResponse dto) {
        return new PlayerSummary(dto.getId(), dto.getMojangId(), dto.getActorId(), dto.getUsername(), dto.getFlags(), dto.getOrbs(), dto.getChatChannel());
    }

    public static InferrisPlayer player(PlayerResponse dto) {
        return new InferrisPlayer(
                dto.getId(),
                dto.getMojangId(),
                dto.getActorId(),
                dto.getUsername(),
                dto.getFlags(),
                dto.getOrbs(),
                dto.getChatChannel(),
                dto.getProfile() == null ? null : embeddedPlayerProfile(dto.getProfile()),
                dto.getBadges(),
                dto.getRankAssignments() == null ? List.of() : dto.getRankAssignments().stream()
                        .map(DomainMappers::playerRankSummary)
                        .toList(),
                dto.getCreatedAtMs(),
                dto.getLastSeenAtMs(),
                dto.getLastServerId() == null ? null : UUID.fromString(dto.getLastServerId())
        );
    }

    public static EmbeddedPlayerProfile embeddedPlayerProfile(PlayerProfileEmbeddedResponse dto) {
        return new EmbeddedPlayerProfile(
                dto.getBio(),
                dto.getPronouns(),
                dto.getFeaturedBadgeId(),
                dto.getLocale(),
                jsonElement(dto.getPreferences())
        );
    }

    public static PlayerProfile playerProfile(PlayerProfileResponse dto) {
        return new PlayerProfile(
                dto.getPlayerId(),
                dto.getBio(),
                dto.getPronouns(),
                dto.getFeaturedBadgeId(),
                dto.getLocale(),
                jsonElement(dto.getPreferences())
        );
    }

    public static PlayerRankSummary playerRankSummary(PlayerRankSummaryResponse dto) {
        return new PlayerRankSummary(dto.getGroupKey(), dto.getRankKey());
    }

    public static PlayerRankAssignment playerRankAssignment(PlayerRankAssignmentResponse dto) {
        return new PlayerRankAssignment(
                dto.getPlayerId(),
                dto.getGroupKey(),
                dto.getRankKey(),
                dto.getAssignedAtMs(),
                dto.getAssignedByActorId(),
                dto.getSource()
        );
    }

    public static PlayerBadgeAssignment playerBadgeAssignment(PlayerBadgeAssignmentResponse dto) {
        return new PlayerBadgeAssignment(dto.getPlayerId(), dto.getBadgeId(), dto.getEarnedAtMs(), dto.getSource());
    }

    public static PlayerFlagDefinition playerFlagDefinition(PlayerFlagDefinitionResponse dto) {
        return new PlayerFlagDefinition(
                dto.getKey(),
                dto.getBitPosition(),
                dto.getBitValue(),
                dto.getLabel(),
                dto.getDescription(),
                dto.getIsActive(),
                dto.getSource().getValue()
        );
    }

    public static PlayerFlagBitmask playerFlagBitmask(PlayerFlagBitmaskResponse dto) {
        return new PlayerFlagBitmask(
                dto.getValue(),
                dto.getBinary(),
                dto.getFlags() == null ? List.of() : dto.getFlags().stream()
                        .map(DomainMappers::playerFlagDefinition)
                        .toList(),
                dto.getUnknownBits()
        );
    }

    public static Punishment punishment(PunishmentResponse dto) {
        return new Punishment(
                dto.getId(),
                dto.getSubjectActorId(),
                dto.getIssuerActorId(),
                dto.getServerOriginId(),
                dto.getType().getValue(),
                dto.getReason(),
                dto.getIsSilent(),
                dto.getIsActive(),
                dto.getEndsAtMs(),
                dto.getNote(),
                dto.getLiftedCause() == null ? null : dto.getLiftedCause().getValue(),
                dto.getLiftedAtMs(),
                dto.getLiftedByActorId(),
                dto.getLiftNote(),
                dto.getCreatedAtMs(),
                dto.getUpdatedAtMs()
        );
    }

    public static Punishment punishment(PunishmentListItemResponse dto) {
        return new Punishment(
                dto.getId(),
                dto.getSubjectActorId(),
                dto.getIssuerActorId(),
                dto.getServerOriginId(),
                dto.getType().getValue(),
                dto.getReason(),
                dto.getIsSilent(),
                dto.getIsActive(),
                dto.getEndsAtMs(),
                dto.getNote(),
                dto.getLiftedCause() == null ? null : dto.getLiftedCause().getValue(),
                dto.getLiftedAtMs(),
                dto.getLiftedByActorId(),
                dto.getLiftNote(),
                dto.getCreatedAtMs(),
                dto.getUpdatedAtMs()
        );
    }

    public static InferrisServer server(ServerResponse dto) {
        return new InferrisServer(
                UUID.fromString(dto.getId()),
                dto.getName(),
                dto.getType(),
                dto.getEnvironment(),
                dto.getPort(),
                dto.getCreatedAtMs(),
                dto.getLastUpdatedAtMs()
        );
    }

    public static ServerAccessPolicy access(AccessResponse dto) {
        return new ServerAccessPolicy(
                UUID.fromString(dto.getId()),
                dto.getMode(),
                uuidOrNull(dto.getRequiredPermissionId()),
                dto.getRequiredRankKey(),
                dto.getNote(),
                dto.getCreatedAtMs(),
                dto.getUpdatedAtMs()
        );
    }

    public static ServerLockdown lockdown(LockdownResponse dto) {
        return new ServerLockdown(
                UUID.fromString(dto.getId()),
                dto.getScope(),
                uuidOrNull(dto.getServerId()),
                dto.getRequiredRankKey(),
                dto.getReason(),
                uuidOrNull(dto.getIssuedByActorId()),
                dto.getIsActive(),
                dto.getStartedAtMs(),
                dto.getEndsAtMs()
        );
    }

    public static Report report(ReportResponse dto) {
        return new Report(
                dto.getId(),
                dto.getReporterActorId(),
                dto.getSubjectActorId(),
                dto.getSelectedReason(),
                dto.getReasonDescription(),
                dto.getStatus().getValue(),
                dto.getSeverity().getValue(),
                dto.getResolution() == null ? null : dto.getResolution().getValue(),
                dto.getOriginServerId(),
                dto.getAssignedToActorId(),
                dto.getTriagedByActorId(),
                dto.getTriagedAtMs(),
                dto.getClosedByActorId(),
                dto.getClosedAtMs(),
                dto.getResolutionNote(),
                dto.getCreatedAtMs(),
                dto.getUpdatedAtMs()
        );
    }

    public static Report report(ReportListItemResponse dto) {
        return new Report(
                dto.getId(),
                dto.getReporterActorId(),
                dto.getSubjectActorId(),
                dto.getSelectedReason(),
                dto.getReasonDescription(),
                dto.getStatus().getValue(),
                dto.getSeverity().getValue(),
                dto.getResolution() == null ? null : dto.getResolution().getValue(),
                dto.getOriginServerId(),
                dto.getAssignedToActorId(),
                dto.getTriagedByActorId(),
                dto.getTriagedAtMs(),
                dto.getClosedByActorId(),
                dto.getClosedAtMs(),
                dto.getResolutionNote(),
                dto.getCreatedAtMs(),
                dto.getUpdatedAtMs()
        );
    }

    public static ReportComment reportComment(ReportCommentResponse dto) {
        return new ReportComment(
                dto.getId(),
                dto.getReportId(),
                dto.getAuthorActorId(),
                dto.getParentCommentId(),
                dto.getCommentText(),
                dto.getIsSticky(),
                dto.getCreatedAtMs(),
                dto.getEditedAtMs()
        );
    }

    public static ChatMessage chatMessage(ChatMessageResponse dto) {
        return new ChatMessage(
                dto.getId(),
                dto.getProducerMessageId(),
                dto.getIngestStreamId(),
                dto.getActorId(),
                dto.getPlayerId(),
                dto.getOriginServerId(),
                dto.getChannelKey(),
                dto.getMessage(),
                dto.getVerdict().getValue(),
                dto.getModerationReason(),
                mapObject(dto.getModerationMetadata()),
                dto.getIsFlagged(),
                dto.getOccurredAtMs(),
                dto.getPersistenceState().getValue()
        );
    }

    public static ChatMessage chatMessage(ChatMessageListItemResponse dto) {
        return new ChatMessage(
                dto.getId(),
                dto.getProducerMessageId(),
                dto.getIngestStreamId(),
                dto.getActorId(),
                dto.getPlayerId(),
                dto.getOriginServerId(),
                dto.getChannelKey(),
                dto.getMessage(),
                dto.getVerdict().getValue(),
                dto.getModerationReason(),
                mapObject(dto.getModerationMetadata()),
                dto.getIsFlagged(),
                dto.getOccurredAtMs(),
                dto.getPersistenceState().getValue()
        );
    }

    private static JsonElement jsonElement(Object value) {
        return value == null ? null : JsonParser.parseString(GSON.toJson(value));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> mapObject(Object value) {
        if (value == null) {
            return Map.of();
        }
        if (value instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        return GSON.fromJson(GSON.toJson(value), Map.class);
    }
}
