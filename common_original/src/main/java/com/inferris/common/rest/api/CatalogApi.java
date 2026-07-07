package com.inferris.common.rest.api;

import com.inferris.common.rest.dto.catalog.CatalogDto;
import com.inferris.common.rest.dto.common.ApiListEnvelope;
import com.inferris.common.rest.dto.server.ServerDto;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface CatalogApi {
    @GET("groups")
    Call<ApiListEnvelope<CatalogDto.GroupResponse>> listGroups(@Query("staffOnly") Boolean staffOnly);

    @GET("ranks")
    Call<ApiListEnvelope<CatalogDto.RankResponse>> listRanks(
            @Query("groupKey") String groupKey,
            @Query("staffOnly") Boolean staffOnly,
            @Query("includeInactive") Boolean includeInactive
    );

    @GET("badges")
    Call<ApiListEnvelope<CatalogDto.BadgeResponse>> listBadges(@Query("includeInactive") Boolean includeInactive);

    @GET("servers")
    Call<ApiListEnvelope<ServerDto.ServerResponse>> listServers();
}
