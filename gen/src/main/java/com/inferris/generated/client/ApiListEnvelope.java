package com.inferris.generated.client;

import java.util.List;

public record ApiListEnvelope<T>(List<T> data, Meta meta) {
    public record Meta(int count) {
    }
}
