package com.inferris.common.rest.api;

import com.inferris.common.rest.dto.common.ApiEnvelope;
import com.inferris.common.rest.dto.common.ApiListEnvelope;
import com.inferris.common.rest.dto.modcase.ModCaseDto;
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

public interface ModCaseApi {
    @GET("mod-cases")
    Call<ApiListEnvelope<ModCaseDto.ModCaseResponse>> listModCases(@QueryMap Map<String, String> query);

    @POST("mod-cases")
    Call<ApiEnvelope<ModCaseDto.ModCaseResponse>> createModCase(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Body ModCaseDto.CreateModCaseRequest body
    );

    @GET("mod-cases/{caseId}")
    Call<ApiEnvelope<ModCaseDto.ModCaseResponse>> getModCase(@Path("caseId") UUID caseId);

    @PATCH("mod-cases/{caseId}")
    Call<ApiEnvelope<ModCaseDto.ModCaseResponse>> updateModCase(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("caseId") UUID caseId,
            @Body ModCaseDto.UpdateModCaseRequest body
    );

    @GET("mod-cases/{caseId}/actors")
    Call<ApiListEnvelope<ModCaseDto.ModCaseActorResponse>> listActors(@Path("caseId") UUID caseId);

    @POST("mod-cases/{caseId}/actors")
    Call<ApiEnvelope<ModCaseDto.ModCaseActorResponse>> createActor(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("caseId") UUID caseId,
            @Body ModCaseDto.CreateModCaseActorRequest body
    );
}
