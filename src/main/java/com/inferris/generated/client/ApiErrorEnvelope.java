package com.inferris.generated.client;

import java.util.List;

public record ApiErrorEnvelope(ErrorBody error) {
    public record ErrorBody(String code, String message, Object details, List<Issue> issues) {
    }

    public record Issue(List<Object> path, String message) {
    }
}
