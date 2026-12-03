package com.inferris.common.rest.api;

import com.inferris.common.rest.InferrisHeaders;
import com.inferris.common.rest.generated.dto.ReplacePlayerRankAssignment200Response;
import com.inferris.common.rest.generated.dto.ReplacePlayerRankAssignmentRequest;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.PUT;
import retrofit2.http.Path;

public interface AuthorizedPlayersApi {
    @Headers("Content-Type:application/json")
    @PUT("players/{playerId}/ranks/{groupKey}/{rankKey}")
    Call<ReplacePlayerRankAssignment200Response> replacePlayerRankAssignment(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("playerId") String playerId,
            @Path("groupKey") String groupKey,
            @Path("rankKey") String rankKey,
            @Body ReplacePlayerRankAssignmentRequest request
    );

    @DELETE("players/{playerId}/ranks/{groupKey}/{rankKey}")
    Call<Void> deletePlayerRankAssignment(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("playerId") String playerId,
            @Path("groupKey") String groupKey,
            @Path("rankKey") String rankKey
    );
}
