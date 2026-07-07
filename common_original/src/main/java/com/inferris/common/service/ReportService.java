package com.inferris.common.service;

import com.inferris.common.domain.report.Report;
import com.inferris.common.domain.report.ReportComment;
import com.inferris.common.rest.client.ReportClient;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.dto.report.ReportDto;
import com.inferris.common.rest.mapper.DomainMappers;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ReportService {
    private final ReportClient client;

    public ReportService(ReportClient client) {
        this.client = Objects.requireNonNull(client, "client");
    }

    public CompletableFuture<List<Report>> listReports(Map<String, String> query) {
        return client.listReports(query).thenApply(rows -> rows.stream().map(DomainMappers::report).toList());
    }

    public CompletableFuture<Report> createReport(ReportDto.CreateReportRequest request) {
        return client.createReport(request).thenApply(DomainMappers::report);
    }

    public CompletableFuture<Report> getReport(UUID reportId) {
        return client.getReport(reportId).thenApply(DomainMappers::report);
    }

    public CompletableFuture<Report> updateReport(
            ActorCredential credential,
            UUID reportId,
            ReportDto.UpdateReportRequest request
    ) {
        return client.updateReport(credential, reportId, request).thenApply(DomainMappers::report);
    }

    public CompletableFuture<List<ReportComment>> listComments(UUID reportId) {
        return client.listComments(reportId).thenApply(rows -> rows.stream().map(DomainMappers::reportComment).toList());
    }

    public CompletableFuture<ReportComment> createComment(
            ActorCredential credential,
            UUID reportId,
            ReportDto.CreateReportCommentRequest request
    ) {
        return client.createComment(credential, reportId, request).thenApply(DomainMappers::reportComment);
    }
}
