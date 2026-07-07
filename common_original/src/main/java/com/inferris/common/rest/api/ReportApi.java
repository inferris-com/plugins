package com.inferris.common.rest.api;

import com.inferris.common.rest.dto.common.ApiEnvelope;
import com.inferris.common.rest.dto.common.ApiListEnvelope;
import com.inferris.common.rest.dto.report.ReportDto;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.QueryMap;

import java.util.Map;
import java.util.UUID;

public interface ReportApi {
    @GET("reports")
    Call<ApiListEnvelope<ReportDto.ReportResponse>> listReports(@QueryMap Map<String, String> query);

    @POST("reports")
    Call<ApiEnvelope<ReportDto.ReportResponse>> createReport(@Body ReportDto.CreateReportRequest body);

    @GET("reports/{reportId}")
    Call<ApiEnvelope<ReportDto.ReportResponse>> getReport(@Path("reportId") UUID reportId);

    @PATCH("reports/{reportId}")
    Call<ApiEnvelope<ReportDto.ReportResponse>> updateReport(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("reportId") UUID reportId,
            @Body ReportDto.UpdateReportRequest body
    );

    @GET("reports/{reportId}/comments")
    Call<ApiListEnvelope<ReportDto.ReportCommentResponse>> listComments(@Path("reportId") UUID reportId);

    @POST("reports/{reportId}/comments")
    Call<ApiEnvelope<ReportDto.ReportCommentResponse>> createComment(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("reportId") UUID reportId,
            @Body ReportDto.CreateReportCommentRequest body
    );
}
