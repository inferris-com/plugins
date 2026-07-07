package com.inferris.common.rest.dto.common;

import java.util.List;

public record ApiErrorEnvelope(ErrorBody error) {
    public record ErrorBody(String code, String message, List<Issue> issues) {
    }

    public record Issue(List<Object> path, String message) {
    }
}
