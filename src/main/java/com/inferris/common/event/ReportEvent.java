package com.inferris.common.event;

import com.inferris.common.domain.report.Report;

public record ReportEvent(String event, Report report) {
    public static final String CREATED = "report.created";

    public boolean isCreated() {
        return CREATED.equals(event);
    }
}
