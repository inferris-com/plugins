package com.inferris.common.service;

import com.inferris.common.domain.report.Report;
import com.inferris.common.domain.report.ReportComment;
import com.inferris.common.rest.ApiCallExecutor;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.generated.api.ReportsApi;
import com.inferris.common.rest.generated.dto.CreateReport201Response;
import com.inferris.common.rest.generated.dto.CreateReportComment201Response;
import com.inferris.common.rest.generated.dto.CreateReportCommentRequest;
import com.inferris.common.rest.generated.dto.CreateReportRequest;
import com.inferris.common.rest.generated.dto.ListReportComments200Response;
import com.inferris.common.rest.generated.dto.ListReports200Response;
import com.inferris.common.rest.generated.dto.UpdateReportRequest;
import com.inferris.common.rest.mapper.DomainMappers;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ReportService {
    private final ReportsApi api;

    public ReportService(ReportsApi api) {
        this.api = Objects.requireNonNull(api, "api");
    }

    public CompletableFuture<List<Report>> listReports(Map<String, String> query) {
        return ApiCallExecutor.list(api.listReports(
                        QueryParameters.integer(query, "limit"),
                        QueryParameters.integer(query, "offset"),
                        QueryParameters.string(query, "include"),
                        QueryParameters.string(query, "reporterActorId"),
                        QueryParameters.string(query, "subjectActorId"),
                        QueryParameters.string(query, "assignedToActorId"),
                        QueryParameters.string(query, "originServerId"),
                        QueryParameters.string(query, "status"),
                        QueryParameters.string(query, "severity"),
                        QueryParameters.string(query, "selectedReason")
                ), ListReports200Response::getData)
                .thenApply(rows -> rows.stream().map(DomainMappers::report).toList());
    }

    public CompletableFuture<Report> createReport(CreateReportRequest request) {
        return ApiCallExecutor.data(api.createReport(request), CreateReport201Response::getData)
                .thenApply(DomainMappers::report);
    }

    public CompletableFuture<Report> getReport(UUID reportId) {
        return ApiCallExecutor.data(api.getReport(reportId.toString()), CreateReport201Response::getData)
                .thenApply(DomainMappers::report);
    }

    public CompletableFuture<Report> updateReport(
            ActorCredential credential,
            UUID reportId,
            UpdateReportRequest request
    ) {
        Objects.requireNonNull(credential, "credential");
        return ApiCallExecutor.data(api.updateReport(reportId.toString(), request), CreateReport201Response::getData)
                .thenApply(DomainMappers::report);
    }

    public CompletableFuture<List<ReportComment>> listComments(UUID reportId) {
        return ApiCallExecutor.list(api.listReportComments(reportId.toString()), ListReportComments200Response::getData)
                .thenApply(rows -> rows.stream().map(DomainMappers::reportComment).toList());
    }

    public CompletableFuture<ReportComment> createComment(
            ActorCredential credential,
            UUID reportId,
            CreateReportCommentRequest request
    ) {
        Objects.requireNonNull(credential, "credential");
        return ApiCallExecutor.data(api.createReportComment(reportId.toString(), request), CreateReportComment201Response::getData)
                .thenApply(DomainMappers::reportComment);
    }
}
