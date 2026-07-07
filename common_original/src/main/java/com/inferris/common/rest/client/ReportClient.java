package com.inferris.common.rest.client;

import com.inferris.common.rest.api.ReportApi;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.dto.report.ReportDto;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ReportClient {
    private final ReportApi api;

    public ReportClient(ReportApi api) {
        this.api = Objects.requireNonNull(api, "api");
    }

    public CompletableFuture<List<ReportDto.ReportResponse>> listReports(Map<String, String> query) {
        return ApiCallExecutor.list(api.listReports(query));
    }

    public CompletableFuture<ReportDto.ReportResponse> createReport(ReportDto.CreateReportRequest request) {
        return ApiCallExecutor.data(api.createReport(request));
    }

    public CompletableFuture<ReportDto.ReportResponse> getReport(UUID reportId) {
        return ApiCallExecutor.data(api.getReport(reportId));
    }

    public CompletableFuture<ReportDto.ReportResponse> updateReport(
            ActorCredential credential,
            UUID reportId,
            ReportDto.UpdateReportRequest request
    ) {
        return ApiCallExecutor.data(api.updateReport(
                credential.authorizationHeader(),
                reportId,
                request
        ));
    }

    public CompletableFuture<List<ReportDto.ReportCommentResponse>> listComments(UUID reportId) {
        return ApiCallExecutor.list(api.listComments(reportId));
    }

    public CompletableFuture<ReportDto.ReportCommentResponse> createComment(
            ActorCredential credential,
            UUID reportId,
            ReportDto.CreateReportCommentRequest request
    ) {
        return ApiCallExecutor.data(api.createComment(
                credential.authorizationHeader(),
                reportId,
                request
        ));
    }
}
