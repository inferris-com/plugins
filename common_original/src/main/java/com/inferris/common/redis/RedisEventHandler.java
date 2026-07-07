package com.inferris.common.redis;

@FunctionalInterface
public interface RedisEventHandler<T> {
    void handle(T event);
}
