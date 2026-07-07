package com.inferris.common.rest.api;

import com.inferris.common.rest.dto.health.HealthDto;
import retrofit2.Call;
import retrofit2.http.GET;

public interface HealthApi {
    @GET("health")
    Call<HealthDto.HealthResponse> health();
}
