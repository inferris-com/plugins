package com.inferris.common.rest.client;

import com.inferris.common.rest.api.PunishmentApi;
import com.inferris.common.rest.domain.ActorCredential;
import com.inferris.common.rest.dto.punishment.PunishmentDto;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class PunishmentClient {
    private final PunishmentApi api;

    public PunishmentClient(PunishmentApi api) {
        this.api = Objects.requireNonNull(api, "api");
    }

    public CompletableFuture<List<PunishmentDto.PunishmentResponse>> listPunishments(Map<String, String> query) {
        return ApiCallExecutor.list(api.listPunishments(query));
    }

    public CompletableFuture<PunishmentDto.PunishmentResponse> getPunishment(UUID punishmentId) {
        return ApiCallExecutor.data(api.getPunishment(punishmentId));
    }

    public CompletableFuture<PunishmentDto.PunishmentResponse> createPunishment(
            ActorCredential credential,
            PunishmentDto.CreatePunishmentRequest request
    ) {
        return ApiCallExecutor.data(api.createPunishment(
                credential.authorizationHeader(),
                request
        ));
    }

    public CompletableFuture<PunishmentDto.PunishmentResponse> revokePunishment(
            ActorCredential credential,
            UUID punishmentId,
            PunishmentDto.RevokePunishmentRequest request
    ) {
        return ApiCallExecutor.data(api.revokePunishment(
                credential.authorizationHeader(),
                punishmentId,
                request
        ));
    }
}
