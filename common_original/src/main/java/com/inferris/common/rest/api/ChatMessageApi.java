package com.inferris.common.rest.api;

import com.inferris.common.rest.dto.chat.ChatMessageDto;
import com.inferris.common.rest.dto.common.ApiEnvelope;
import com.inferris.common.rest.dto.common.ApiListEnvelope;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.QueryMap;

import java.util.Map;

public interface ChatMessageApi {
    @GET("chat-messages")
    Call<ApiListEnvelope<ChatMessageDto.ChatMessageResponse>> listMessages(@QueryMap Map<String, String> query);

    @POST("chat-messages")
    Call<ApiEnvelope<ChatMessageDto.ChatMessageResponse>> createMessage(@Body ChatMessageDto.CreateChatMessageRequest body);

    @POST("chat-messages/batch")
    Call<ApiListEnvelope<ChatMessageDto.ChatMessageResponse>> createBatch(
            @Body ChatMessageDto.CreateChatMessageBatchRequest body
    );
}
