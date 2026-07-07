package com.inferris.common.rest.dto.common;

import java.util.List;

public record ApiListEnvelope<T>(List<T> data, Meta meta) {
    public record Meta(
            int count,
            Integer total,
            Integer limit,
            Integer offset,
            Boolean includePending
    ) {
    }
}
