package com.inferris.common.rest.http;

import com.inferris.common.rest.api.InferrisHeaders;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;

public final class ApiKeyInterceptor implements Interceptor {
    private final String apiKey;

    public ApiKeyInterceptor(String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request request = chain.request();
        if (apiKey == null || apiKey.isBlank()) {
            return chain.proceed(request);
        }

        return chain.proceed(request.newBuilder()
                .header(InferrisHeaders.API_KEY, apiKey)
                .build());
    }
}
