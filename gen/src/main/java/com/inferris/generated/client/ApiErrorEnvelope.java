package com.inferris.generated.client;

public record ApiErrorEnvelope(ErrorBody error) {
    public record ErrorBody(String code, String message, Object details) {
    }
}
