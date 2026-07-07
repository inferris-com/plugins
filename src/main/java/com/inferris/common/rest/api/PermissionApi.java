package com.inferris.common.rest.api;

import com.inferris.common.rest.dto.common.ApiEnvelope;
import com.inferris.common.rest.dto.common.ApiListEnvelope;
import com.inferris.common.rest.dto.permission.PermissionDto;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface PermissionApi {
    @GET("permissions")
    Call<ApiListEnvelope<PermissionDto.PermissionNodeResponse>> listPermissions(
            @Query("includeInactive") Boolean includeInactive,
            @Query("category") String category
    );

    @GET("permissions/{permissionKey}")
    Call<ApiEnvelope<PermissionDto.PermissionNodeResponse>> getPermission(@Path("permissionKey") String permissionKey);

    @GET("permissions/{permissionKey}/rules")
    Call<ApiListEnvelope<PermissionDto.PermissionRuleResponse>> listRules(@Path("permissionKey") String permissionKey);

    @GET("permissions/{permissionKey}/rules/{minRankKey}")
    Call<ApiEnvelope<PermissionDto.PermissionRuleResponse>> getRule(
            @Path("permissionKey") String permissionKey,
            @Path("minRankKey") String minRankKey
    );

    @POST("permissions")
    Call<ApiEnvelope<PermissionDto.PermissionNodeResponse>> createPermission(
            @Body PermissionDto.CreatePermissionNodeRequest body
    );

    @PUT("permissions/{permissionKey}/rules/{minRankKey}")
    Call<ApiEnvelope<PermissionDto.PermissionRuleResponse>> replaceRule(
            @Path("permissionKey") String permissionKey,
            @Path("minRankKey") String minRankKey,
            @Body PermissionDto.ReplacePermissionRuleRequest body
    );
}
