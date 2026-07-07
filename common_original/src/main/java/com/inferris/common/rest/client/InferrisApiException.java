package com.inferris.common.rest.client;

public class InferrisApiException extends RuntimeException {
    private final int statusCode;
    private final String errorBody;

    public InferrisApiException(int statusCode, String errorBody) {
        super(message(statusCode, errorBody));
        this.statusCode = statusCode;
        this.errorBody = errorBody;
    }

    public int statusCode() {
        return statusCode;
    }

    public String errorBody() {
        return errorBody;
    }

    private static String message(int statusCode, String errorBody) {
        if (errorBody == null || errorBody.isBlank()) {
            return "Inferris API request failed with HTTP " + statusCode + ".";
        }
        return "Inferris API request failed with HTTP " + statusCode + ": " + errorBody;
    }
}
