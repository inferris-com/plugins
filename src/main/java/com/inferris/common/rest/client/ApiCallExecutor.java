package com.inferris.common.rest.client;

import com.inferris.common.rest.dto.common.ApiEnvelope;
import com.inferris.common.rest.dto.common.ApiListEnvelope;
import okhttp3.ResponseBody;
import retrofit2.Callback;
import retrofit2.Call;
import retrofit2.Response;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

final class ApiCallExecutor {
    private ApiCallExecutor() {
    }

    static <T> CompletableFuture<T> data(Call<ApiEnvelope<T>> call) {
        return body(call).thenApply(ApiEnvelope::data);
    }

    static <T> CompletableFuture<List<T>> list(Call<ApiListEnvelope<T>> call) {
        return body(call).thenApply(ApiListEnvelope::data);
    }

    static CompletableFuture<Void> empty(Call<Void> call) {
        return execute(call).thenApply(_response -> null);
    }

    static <T> CompletableFuture<T> body(Call<T> call) {
        return execute(call)
                .thenApply(response -> Objects.requireNonNull(response.body(), "API response body was empty."));
    }

    private static <T> CompletableFuture<Response<T>> execute(Call<T> call) {
        CompletableFuture<Response<T>> future = new CompletableFuture<>();
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<T> call, Response<T> response) {
                if (response.isSuccessful()) {
                    future.complete(response);
                    return;
                }

                try {
                    future.completeExceptionally(new InferrisApiException(response.code(), errorBody(response.errorBody())));
                } catch (IOException exception) {
                    future.completeExceptionally(new InferrisClientException("Failed to read Inferris API error response.", exception));
                }
            }

            @Override
            public void onFailure(Call<T> call, Throwable throwable) {
                future.completeExceptionally(new InferrisClientException("Inferris API request failed.", throwable));
            }
        });
        return future;
    }

    private static String errorBody(ResponseBody body) throws IOException {
        return body == null ? null : body.string();
    }
}
