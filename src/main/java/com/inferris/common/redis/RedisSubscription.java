package com.inferris.common.redis;

public interface RedisSubscription extends AutoCloseable {
    String channel();

    @Override
    void close();
}
