package com.inferris.common.rest.service;

import com.inferris.common.domain.punishment.Punishment;
import com.inferris.common.rest.api.PunishmentApi;
import com.inferris.common.rest.dto.common.ApiEnvelope;
import com.inferris.common.rest.dto.common.ApiListEnvelope;
import com.inferris.common.rest.dto.punishment.PunishmentDto;
import com.inferris.common.service.CacheSettings;
import com.inferris.common.service.PunishmentService;
import okhttp3.Request;
import okio.Timeout;
import org.junit.jupiter.api.Test;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PunishmentServiceTest {
    @Test
    void activePunishmentEventPopulatesAndInvalidatesActorCache() {
        UUID actorId = UUID.randomUUID();
        FakePunishmentApi api = new FakePunishmentApi();
        PunishmentService service = new PunishmentService(
                new com.inferris.common.rest.client.PunishmentClient(api),
                CacheSettings.defaults()
        );
        Punishment ban = punishment(actorId, "ban", true);

        service.applyEvent(ban, false);

        assertEquals(ban, service.getActiveBan(actorId).join().orElseThrow());
        assertEquals(0, api.listCalls.get());

        service.applyEvent(punishment(actorId, "ban", false), true);

        assertTrue(service.getActiveBan(actorId).join().isEmpty());
        assertEquals(1, api.listCalls.get());
    }

    private static Punishment punishment(UUID actorId, String type, boolean active) {
        return new Punishment(
                UUID.randomUUID(),
                actorId,
                UUID.randomUUID(),
                null,
                type,
                "Reason",
                false,
                active,
                null,
                null,
                active ? null : "revoked",
                null,
                null,
                null,
                null,
                null
        );
    }

    private static class FakePunishmentApi implements PunishmentApi {
        private final AtomicInteger listCalls = new AtomicInteger();

        @Override
        public Call<ApiListEnvelope<PunishmentDto.PunishmentResponse>> listPunishments(Map<String, String> query) {
            listCalls.incrementAndGet();
            return new CompletedCall<>(new ApiListEnvelope<>(
                    List.of(),
                    new ApiListEnvelope.Meta(0, 0, 1, 0, null)
            ));
        }

        @Override
        public Call<ApiEnvelope<PunishmentDto.PunishmentResponse>> getPunishment(UUID punishmentId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<ApiEnvelope<PunishmentDto.PunishmentResponse>> createPunishment(
                String actingActorId,
                PunishmentDto.CreatePunishmentRequest body
        ) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<ApiEnvelope<PunishmentDto.PunishmentResponse>> revokePunishment(
                String actingActorId,
                UUID punishmentId,
                PunishmentDto.RevokePunishmentRequest body
        ) {
            throw new UnsupportedOperationException();
        }
    }

    private record CompletedCall<T>(T body) implements Call<T> {
        @Override
        public Response<T> execute() throws IOException {
            return Response.success(body);
        }

        @Override
        public void enqueue(Callback<T> callback) {
            callback.onResponse(this, Response.success(body));
        }

        @Override
        public boolean isExecuted() {
            return false;
        }

        @Override
        public void cancel() {
        }

        @Override
        public boolean isCanceled() {
            return false;
        }

        @Override
        public Call<T> clone() {
            return new CompletedCall<>(body);
        }

        @Override
        public Request request() {
            return new Request.Builder().url("http://localhost/").build();
        }

        @Override
        public Timeout timeout() {
            return Timeout.NONE;
        }
    }
}
