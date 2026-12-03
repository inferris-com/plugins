package com.inferris.common.service;

import com.inferris.common.domain.punishment.Punishment;
import com.inferris.common.rest.generated.api.PunishmentsApi;
import com.inferris.common.rest.generated.dto.CreatePunishment201Response;
import com.inferris.common.rest.generated.dto.CreatePunishmentRequest;
import com.inferris.common.rest.generated.dto.ListFriendships200ResponseMeta;
import com.inferris.common.rest.generated.dto.ListPunishments200Response;
import com.inferris.common.rest.generated.dto.RevokePunishmentRequest;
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
                api,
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

    private static class FakePunishmentApi implements PunishmentsApi {
        private final AtomicInteger listCalls = new AtomicInteger();

        @Override
        public Call<ListPunishments200Response> listPunishments(
                Integer limit,
                Integer offset,
                String include,
                String subjectActorId,
                String subjectPlayerId,
                String issuerActorId,
                String serverOriginId,
                String type,
                String active,
                String revoked
        ) {
            listCalls.incrementAndGet();
            return new CompletedCall<>(new ListPunishments200Response()
                    .data(List.of())
                    .meta(new ListFriendships200ResponseMeta().count(0)));
        }

        @Override
        public Call<CreatePunishment201Response> getPunishment(String punishmentId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<CreatePunishment201Response> getPunishmentByCode(String code) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<CreatePunishment201Response> createPunishment(CreatePunishmentRequest body) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Call<CreatePunishment201Response> revokePunishment(String punishmentId, RevokePunishmentRequest body) {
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
