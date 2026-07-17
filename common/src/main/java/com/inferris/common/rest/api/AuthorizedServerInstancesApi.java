package com.inferris.common.rest.api;

import com.inferris.common.rest.InferrisHeaders;
import com.inferris.common.rest.generated.dto.ReconcileServerInstancePresence200Response;
import com.inferris.common.rest.generated.dto.ReconcileServerInstancePresenceRequest;
import com.inferris.common.rest.generated.dto.RecordServerInstanceEvent201Response;
import com.inferris.common.rest.generated.dto.RecordServerInstanceEventRequest;
import com.inferris.common.rest.generated.dto.RecordServerInstanceMetrics201Response;
import com.inferris.common.rest.generated.dto.RecordServerInstanceMetricsRequest;
import com.inferris.common.rest.generated.dto.RefreshServerInstanceHeartbeat200Response;
import com.inferris.common.rest.generated.dto.RefreshServerInstanceHeartbeatRequest;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

public interface AuthorizedServerInstancesApi {
    @Headers("Content-Type:application/json")
    @PUT("server-instances/{serverInstanceId}/heartbeat")
    Call<RefreshServerInstanceHeartbeat200Response> refreshServerInstanceHeartbeat(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("serverInstanceId") String serverInstanceId,
            @Body RefreshServerInstanceHeartbeatRequest request
    );

    @Headers("Content-Type:application/json")
    @POST("server-instances/{serverInstanceId}/metrics")
    Call<RecordServerInstanceMetrics201Response> recordServerInstanceMetrics(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("serverInstanceId") String serverInstanceId,
            @Body RecordServerInstanceMetricsRequest request
    );

    @Headers("Content-Type:application/json")
    @PUT("server-instances/{serverInstanceId}/presence")
    Call<ReconcileServerInstancePresence200Response> reconcileServerInstancePresence(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("serverInstanceId") String serverInstanceId,
            @Body ReconcileServerInstancePresenceRequest request
    );

    @Headers("Content-Type:application/json")
    @POST("server-instances/{serverInstanceId}/events")
    Call<RecordServerInstanceEvent201Response> recordServerInstanceEvent(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("serverInstanceId") String serverInstanceId,
            @Body RecordServerInstanceEventRequest request
    );
}
