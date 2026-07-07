package com.inferris.common.rest.api;

import com.inferris.common.rest.dto.common.ApiEnvelope;
import com.inferris.common.rest.dto.common.ApiListEnvelope;
import com.inferris.common.rest.dto.watchlist.WatchlistDto;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.QueryMap;

import java.util.Map;

public interface WatchlistApi {
    @GET("watchlist")
    Call<ApiListEnvelope<WatchlistDto.WatchlistEntryResponse>> listEntries(@QueryMap Map<String, String> query);

    @GET("watchlist/active")
    Call<ApiEnvelope<WatchlistDto.WatchlistEntryResponse>> getActiveEntry(@QueryMap Map<String, String> query);

    @POST("watchlist")
    Call<ApiEnvelope<WatchlistDto.WatchlistEntryResponse>> addEntry(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Body WatchlistDto.AddWatchlistEntryRequest body
    );

    @POST("watchlist/clear")
    Call<ApiEnvelope<WatchlistDto.WatchlistEntryResponse>> clearEntry(
            @Header(InferrisHeaders.AUTHORIZATION) String authorization,
            @Body WatchlistDto.ClearWatchlistEntryRequest body
    );
}
