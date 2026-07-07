package com.inferris.common.domain.report;

import java.util.UUID;

public record ReportComment(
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
