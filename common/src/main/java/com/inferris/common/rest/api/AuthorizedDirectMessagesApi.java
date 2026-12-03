package com.inferris.common.rest.api;

import com.inferris.common.rest.InferrisHeaders;
import com.inferris.common.rest.generated.dto.ClaimDirectMessage200Response;
import com.inferris.common.rest.generated.dto.GetDirectMessagePreferences200Response;
import com.inferris.common.rest.generated.dto.ListDirectMessageIgnores200Response;
import com.inferris.common.rest.generated.dto.SendDirectMessage201Response;
import com.inferris.common.rest.generated.dto.SendDirectMessageRequest;
import com.inferris.common.rest.generated.dto.SetDirectMessagePreferencesRequest;
import retrofit2.Call;
import retrofit2.http.*;

/** Session-authenticated counterparts of the generated DirectMessagesApi. */
public interface AuthorizedDirectMessagesApi {
    @POST("chat-messages/direct")
    Call<SendDirectMessage201Response> send(@Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Body SendDirectMessageRequest request);

    @POST("chat-messages/direct/{messageId}/claim")
    Call<ClaimDirectMessage200Response> claim(@Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("messageId") String messageId);

    @POST("chat-messages/direct/{messageId}/ack")
    Call<Void> acknowledge(@Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("messageId") String messageId);

    @GET("chat-messages/direct/preferences")
    Call<GetDirectMessagePreferences200Response> preferences(@Header(InferrisHeaders.AUTHORIZATION) String authorization);

    @PUT("chat-messages/direct/preferences")
    Call<GetDirectMessagePreferences200Response> setPreferences(@Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Body SetDirectMessagePreferencesRequest request);

    @GET("chat-messages/direct/ignores")
    Call<ListDirectMessageIgnores200Response> ignores(@Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Query("limit") int limit, @Query("offset") int offset);

    @PUT("chat-messages/direct/ignores/{otherPlayerId}")
    Call<Void> ignore(@Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("otherPlayerId") String otherPlayerId);

    @DELETE("chat-messages/direct/ignores/{otherPlayerId}")
    Call<Void> unignore(@Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Path("otherPlayerId") String otherPlayerId);
}
