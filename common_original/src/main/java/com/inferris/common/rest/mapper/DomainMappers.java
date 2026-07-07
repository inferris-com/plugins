package com.inferris.common.rest.mapper;

import com.inferris.common.domain.actor.Actor;
import com.inferris.common.domain.catalog.Badge;
import com.inferris.common.domain.catalog.Group;
import com.inferris.common.domain.catalog.Rank;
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
import com.inferris.common.domain.watchlist.WatchlistEntry;
import com.inferris.common.rest.dto.actor.ActorDto;
import com.inferris.common.rest.dto.catalog.CatalogDto;
import com.inferris.common.rest.dto.chat.ChatMessageDto;
import com.inferris.common.rest.dto.permission.PermissionDto;
import com.inferris.common.rest.dto.player.PlayerDto;
import com.inferris.common.rest.dto.punishment.PunishmentDto;
import com.inferris.common.rest.dto.report.ReportDto;
import com.inferris.common.rest.dto.server.ServerDto;
import com.inferris.common.rest.dto.watchlist.WatchlistDto;

import java.util.List;

public final class DomainMappers {
    private DomainMappers() {
    }

    public static Actor actor(ActorDto.ActorResponse dto) {
        return new Actor(dto.id(), dto.name(), dto.type(), null, dto.createdAtMs(), dto.lastUpdatedAtMs());
    }

    public static Group group(CatalogDto.GroupResponse dto) {
        return new Group(dto.key(), dto.label(), dto.priority(), dto.isStaff(), dto.createdAtMs(), dto.updatedAtMs());
    }

    public static Rank rank(CatalogDto.RankResponse dto) {
        return new Rank(
                dto.key(),
                dto.groupKey(),
                dto.label(),
                dto.description(),
                dto.displayTag(),
                dto.usernameColorHex(),
                dto.tier(),
                dto.isStaff(),
                dto.isActive(),
                dto.createdAtMs(),
                dto.updatedAtMs()
        );
    }

    public static Badge badge(CatalogDto.BadgeResponse dto) {
        return new Badge(
                dto.id(),
                dto.key(),
                dto.label(),
                dto.description(),
                dto.color(),
                dto.emoji(),
                dto.displayOrder(),
                dto.isActive()
        );
    }

    public static PermissionNode permissionNode(PermissionDto.PermissionNodeResponse dto) {
        return new PermissionNode(
                dto.id(),
                dto.key(),
                dto.category(),
                dto.description(),
                dto.isActive(),
                dto.createdAtMs(),
                dto.updatedAtMs()
        );
    }

    public static PermissionRule permissionRule(PermissionDto.PermissionRuleResponse dto) {
        return new PermissionRule(
                dto.permissionId(),
                dto.permissionKey(),
                dto.rankKey(),
                dto.effect(),
                dto.createdAtMs(),
                dto.updatedAtMs()
        );
    }

    public static PlayerSummary playerSummary(PlayerDto.PlayerSummaryResponse dto) {
        return new PlayerSummary(dto.id(), dto.mojangId(), dto.actorId(), dto.username(), dto.flags(), dto.orbs(), dto.chatChannel());
    }

    public static InferrisPlayer player(PlayerDto.PlayerResponse dto) {
        return new InferrisPlayer(
                dto.id(),
                dto.mojangId(),
                dto.actorId(),
                dto.username(),
                dto.flags(),
                dto.orbs(),
                dto.chatChannel(),
                dto.profile() == null ? null : embeddedPlayerProfile(dto.profile()),
                dto.badges(),
                dto.rankAssignments() == null ? List.of() : dto.rankAssignments().stream()
                        .map(DomainMappers::playerRankSummary)
                        .toList(),
                dto.createdAtMs(),
                dto.lastSeenAtMs(),
                dto.lastServerId()
        );
    }

    public static EmbeddedPlayerProfile embeddedPlayerProfile(PlayerDto.PlayerProfileEmbeddedResponse dto) {
        return new EmbeddedPlayerProfile(
                dto.bio(),
                dto.pronouns(),
                dto.featuredBadgeId(),
                dto.locale(),
                dto.preferences()
        );
    }

    public static PlayerProfile playerProfile(PlayerDto.PlayerProfileResponse dto) {
        return new PlayerProfile(
                dto.playerId(),
                dto.bio(),
                dto.pronouns(),
                dto.featuredBadgeId(),
                dto.locale(),
                dto.preferences()
        );
    }

    public static PlayerRankSummary playerRankSummary(PlayerDto.PlayerRankSummaryResponse dto) {
        return new PlayerRankSummary(dto.groupKey(), dto.rankKey());
    }

    public static PlayerRankAssignment playerRankAssignment(PlayerDto.PlayerRankAssignmentResponse dto) {
        return new PlayerRankAssignment(
                dto.playerId(),
                dto.groupKey(),
                dto.rankKey(),
                dto.assignedAtMs(),
                dto.assignedByActorId(),
                dto.source()
        );
    }

    public static PlayerBadgeAssignment playerBadgeAssignment(PlayerDto.PlayerBadgeAssignmentResponse dto) {
        return new PlayerBadgeAssignment(dto.playerId(), dto.badgeId(), dto.earnedAtMs(), dto.source());
    }

    public static PlayerFlagDefinition playerFlagDefinition(PlayerDto.PlayerFlagDefinitionResponse dto) {
        return new PlayerFlagDefinition(
                dto.key(),
                dto.bitPosition(),
                dto.bitValue(),
                dto.label(),
                dto.description(),
                dto.isActive()
        );
    }

    public static PlayerFlagBitmask playerFlagBitmask(PlayerDto.PlayerFlagBitmaskResponse dto) {
        return new PlayerFlagBitmask(
                dto.value(),
                dto.binary(),
                dto.flags() == null ? List.of() : dto.flags().stream()
                        .map(DomainMappers::playerFlagDefinition)
                        .toList(),
                dto.unknownBits()
        );
    }

    public static Punishment punishment(PunishmentDto.PunishmentResponse dto) {
        return new Punishment(
                dto.id(),
                dto.subjectActorId(),
                dto.issuerActorId(),
                dto.serverOriginId(),
                dto.type(),
                dto.reason(),
                dto.isSilent(),
                dto.isActive(),
                dto.endsAtMs(),
                dto.note(),
                dto.liftedCause(),
                dto.liftedAtMs(),
                dto.liftedByActorId(),
                dto.liftNote(),
                dto.createdAtMs(),
                dto.updatedAtMs()
        );
    }

    public static InferrisServer server(ServerDto.ServerResponse dto) {
        return new InferrisServer(
                dto.id(),
                dto.name(),
                dto.type(),
                dto.environment(),
                dto.status(),
                dto.port(),
                dto.version(),
                dto.lastStartedAtMs(),
                dto.lastHeartbeatAtMs(),
                dto.createdAtMs(),
                dto.lastUpdatedAtMs()
        );
    }

    public static ServerAccessPolicy access(ServerDto.AccessResponse dto) {
        return new ServerAccessPolicy(
                dto.id(),
                dto.mode(),
                dto.requiredPermissionId(),
                dto.requiredRankKey(),
                dto.note(),
                dto.createdAtMs(),
                dto.updatedAtMs()
        );
    }

    public static ServerLockdown lockdown(ServerDto.LockdownResponse dto) {
        return new ServerLockdown(
                dto.id(),
                dto.scope(),
                dto.serverId(),
                dto.requiredRankKey(),
                dto.reason(),
                dto.issuedByActorId(),
                dto.isActive(),
                dto.startedAtMs(),
                dto.endsAtMs()
        );
    }

    public static Report report(ReportDto.ReportResponse dto) {
        return new Report(
                dto.id(),
                dto.reporterActorId(),
                dto.subjectActorId(),
                dto.selectedReason(),
                dto.reasonDescription(),
                dto.status(),
                dto.severity(),
                dto.resolution(),
                dto.originServerId(),
                dto.assignedToActorId(),
                dto.triagedByActorId(),
                dto.triagedAtMs(),
                dto.closedByActorId(),
                dto.closedAtMs(),
                dto.resolutionNote(),
                dto.createdAtMs(),
                dto.updatedAtMs()
        );
    }

    public static ReportComment reportComment(ReportDto.ReportCommentResponse dto) {
        return new ReportComment(
                dto.id(),
                dto.reportId(),
                dto.authorActorId(),
                dto.parentCommentId(),
                dto.commentText(),
                dto.isSticky(),
                dto.createdAtMs(),
                dto.editedAtMs()
        );
    }

    public static WatchlistEntry watchlistEntry(WatchlistDto.WatchlistEntryResponse dto) {
        return new WatchlistEntry(
                dto.id(),
                dto.subjectActorId(),
                dto.subjectPlayerId(),
                dto.subjectUsername(),
                dto.addedByActorId(),
                dto.reason(),
                dto.severity(),
                dto.alertOnJoin(),
                dto.alertOnChat(),
                dto.alertNote(),
                dto.expiresAtMs(),
                dto.clearedByActorId(),
                dto.clearedAtMs(),
                dto.addedAtMs(),
                dto.updatedAtMs()
        );
    }

    public static ChatMessage chatMessage(ChatMessageDto.ChatMessageResponse dto) {
        return new ChatMessage(
                dto.id(),
                dto.producerMessageId(),
                dto.ingestStreamId(),
                dto.actorId(),
                dto.playerId(),
                dto.originServerId(),
                dto.channelKey(),
                dto.message(),
                dto.verdict(),
                dto.moderationReason(),
                dto.moderationMetadata(),
                dto.isFlagged(),
                dto.occurredAtMs(),
                dto.persistenceState()
        );
    }
}
