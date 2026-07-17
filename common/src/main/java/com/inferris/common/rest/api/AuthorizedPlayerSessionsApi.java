package com.inferris.common.rest.api;

import com.inferris.common.rest.generated.dto.StartMinecraftServerVisit201Response;
import com.inferris.common.rest.generated.dto.StartMinecraftServerVisitRequest;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface AuthorizedPlayerSessionsApi {
    @Headers({
            "Content-Type:application/json"
    })
    @POST("servers/{serverId}/server-visits")
    Call<StartMinecraftServerVisit201Response> startMinecraftServerVisit(
            @Header("Authorization") String authorization,
            @Path("serverId") String serverId,
            @Body StartMinecraftServerVisitRequest request
    );

    @DELETE("servers/{serverId}/server-visits/{mojangId}")
    Call<Void> endMinecraftServerVisit(
            @Header("Authorization") String authorization,
            @Path("serverId") String serverId,
            @Path("mojangId") String mojangId
    );
}
