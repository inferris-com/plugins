package com.inferris.common.rest.dto.report;

import com.inferris.common.rest.domain.ActorSubject;

import java.util.Objects;
import java.util.UUID;

public final class ReportDto {
    private ReportDto() {
    }

    public record ReportResponse(
            UUID id,
            UUID reporterActorId,
            UUID subjectActorId,
            String selectedReason,
            String reasonDescription,
            String status,
            String severity,
            String resolution,
            UUID originServerId,
            UUID assignedToActorId,
            UUID triagedByActorId,
            String triagedAtMs,
            UUID closedByActorId,
            String closedAtMs,
            String resolutionNote,
            String createdAtMs,
            String updatedAtMs
    ) {
    }

    public record CreateReportRequest(
            UUID reporterActorId,
            UUID reporterPlayerId,
            UUID subjectActorId,
            UUID subjectPlayerId,
            String selectedReason,
            String reasonDescription,
            UUID originServerId
    ) {
        public static CreateReportRequest forSubjects(
                ActorSubject reporter,
                ActorSubject subject,
                String selectedReason,
                String reasonDescription,
                UUID originServerId
        ) {
            Objects.requireNonNull(reporter, "reporter");
            Objects.requireNonNull(subject, "subject");
            return new CreateReportRequest(
                    reporter.actorId().orElse(null),
                    reporter.playerId().orElse(null),
                    subject.actorId().orElse(null),
                    subject.playerId().orElse(null),
                    selectedReason,
                    reasonDescription,
                    originServerId
            );
        }
    }

    public record UpdateReportRequest(
            String status,
            String severity,
            UUID assignedToActorId,
            String resolution,
            String resolutionNote
    ) {
    }

    public record ReportCommentResponse(
            UUID id,
            UUID reportId,
            UUID authorActorId,
            UUID parentCommentId,
            String commentText,
            boolean isSticky,
            String createdAtMs,
            String editedAtMs
    ) {
    }

    public record CreateReportCommentRequest(
            UUID parentCommentId,
            String commentText,
            Boolean isSticky
    ) {
    }
}
