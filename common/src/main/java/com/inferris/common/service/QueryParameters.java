package com.inferris.common.service;

import java.util.Map;

final class QueryParameters {
    private QueryParameters() {
    }

    static String string(Map<String, String> query, String key) {
        return query == null ? null : query.get(key);
    }

    static Integer integer(Map<String, String> query, String key) {
        String value = string(query, key);
        return value == null || value.isBlank() ? null : Integer.valueOf(value);
    }
}
