package com.inferris.common.rest.http;

import com.inferris.common.logging.InferrisLogger;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

public class RestDiagnosticsInterceptor implements Interceptor {
    private final InferrisLogger logger;
    private final boolean logAllRequests;
    private final long slowThresholdMs;

    public RestDiagnosticsInterceptor(
            InferrisLogger logger,
            boolean logAllRequests,
            long slowThresholdMs
    ) {
        this.logger = Objects.requireNonNull(logger, "logger");
        this.logAllRequests = logAllRequests;
        this.slowThresholdMs = slowThresholdMs;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request request = chain.request();
        long startedAtNs = System.nanoTime();
        try {
            Response response = chain.proceed(request);
            long durationMs = elapsedMs(startedAtNs);
            log(request, response.code(), durationMs, null);
            return response;
        } catch (IOException exception) {
            long durationMs = elapsedMs(startedAtNs);
            log(request, null, durationMs, exception);
            throw exception;
        }
    }

    private void log(Request request, Integer statusCode, long durationMs, IOException exception) {
        boolean slow = slowThresholdMs > 0 && durationMs >= slowThresholdMs;
        if (!logAllRequests && !slow && exception == null) {
            return;
        }

        String operation = request.method() + " " + request.url().encodedPath();
        if (exception != null) {
            logger.warn(
                    "Inferris API call failed: operation={} durationMs={} error={}",
                    operation,
                    durationMs,
                    exception.getClass().getSimpleName()
            );
            return;
        }

        String message = slow
                ? "Slow Inferris API call: operation={} status={} durationMs={}"
                : "Inferris API call: operation={} status={} durationMs={}";
        logger.info(message, operation, statusCode, durationMs);
    }

    private static long elapsedMs(long startedAtNs) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAtNs);
    }
}
